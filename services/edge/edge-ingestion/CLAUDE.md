# CLAUDE.md — Edge Ingestion Service

## Descripción

Primer punto de entrada de datos en la capa edge.
Se suscribe a Mosquitto (MQTT local) y recibe todas las lecturas de sensores
del campo. Valida, normaliza y almacena en TimescaleDB local.
Implementa el patrón **store-and-forward** — guarda lecturas aunque no haya
conectividad con el cloud.

**Puerto:** 9081
**Paquete base:** `es.upv.ditmar.agricloud.edge.ingestion`
**Base de datos:** TimescaleDB edge — `agricloud_edge` (puerto 5433)

---

## Dependencias Maven

```xml
<dependencies>
    <dependency>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-web</artifactId>
    </dependency>
    <dependency>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-data-jpa</artifactId>
    </dependency>
    <dependency>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-validation</artifactId>
    </dependency>
    <dependency>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-actuator</artifactId>
    </dependency>
    <dependency>
        <groupId>org.postgresql</groupId>
        <artifactId>postgresql</artifactId>
        <scope>runtime</scope>
    </dependency>
    <dependency>
        <groupId>org.projectlombok</groupId>
        <artifactId>lombok</artifactId>
        <optional>true</optional>
    </dependency>
    <!-- MQTT para suscripción a Mosquitto local -->
    <dependency>
        <groupId>org.springframework.integration</groupId>
        <artifactId>spring-integration-mqtt</artifactId>
    </dependency>
    <dependency>
        <groupId>org.eclipse.paho</groupId>
        <artifactId>org.eclipse.paho.client.mqttv3</artifactId>
        <version>1.2.5</version>
    </dependency>
    <!-- ULID — IDs ordenables por tiempo -->
    <dependency>
        <groupId>com.github.f4b6a3</groupId>
        <artifactId>ulid-creator</artifactId>
        <version>5.2.3</version>
    </dependency>
</dependencies>
```

---

## Modelo de Datos

### Entidad: SensorReading (hypertable TimescaleDB)

```java
@Entity
@Table(name = "sensor_readings")
public class SensorReading {
    @Id
    @Column(name = "id", updatable = false, nullable = false)
    private String id; // ULID

    @Column(name = "tenant_id", nullable = false)
    private String tenantId;

    @Column(name = "finca_id", nullable = false)
    private String fincaId;

    @Column(name = "parcela_id", nullable = false)
    private String parcelaId;

    @Column(name = "device_id", nullable = false)
    private String deviceId;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_sensor", nullable = false)
    private TipoSensor tipoSensor; // HUMEDAD_SUELO | TEMPERATURA | HUMEDAD_AIRE | LLUVIA

    @Column(nullable = false)
    private Double valor;

    @Column(nullable = false)
    private String unidad; // %, °C, mm

    @Column(name = "timestamp", nullable = false)
    private LocalDateTime timestamp; // timestamp de la lectura del sensor

    @Column(name = "ingested_at", nullable = false)
    private LocalDateTime ingestedAt; // timestamp de ingesta en el edge

    @Enumerated(EnumType.STRING)
    @Column(name = "sync_estado", nullable = false)
    private SyncEstado syncEstado; // PENDIENTE | SINCRONIZADO

    @PrePersist
    public void prePersist() {
        if (this.id == null) {
            this.id = UlidCreator.getUlid().toString();
        }
        this.ingestedAt = LocalDateTime.now();
        this.syncEstado = SyncEstado.PENDIENTE;
    }
}
```

### Enums

```java
public enum TipoSensor {
    HUMEDAD_SUELO, TEMPERATURA, HUMEDAD_AIRE, LLUVIA
}

public enum SyncEstado {
    PENDIENTE,    // aún no sincronizado con cloud
    SINCRONIZADO  // ya enviado al cloud por edge-sync
}
```

---

## Tópico MQTT Suscrito

```
/field/#
```

Captura todas las lecturas de todos los sensores de todas las parcelas.
El tópico completo tiene la forma:
```
/field/{tenantId}/{fincaId}/{parcelaId}/sensor/{deviceId}/{tipoSensor}
```

Ejemplo:
```
/field/tenant-demo-01/finca-01/parcela-01/sensor/SENSOR-01/soil_moisture
Payload: {"valor": 35.2, "unidad": "%", "timestamp": "2026-06-01T10:00:00"}
```

---

## Endpoints REST

### GET /api/edge/readings
Lista lecturas almacenadas localmente con filtros.

**Query params:**
- `parcelaId` (opcional)
- `deviceId` (opcional)
- `tipoSensor` (opcional)
- `desde` (opcional) — ISO datetime
- `hasta` (opcional) — ISO datetime
- `syncEstado` (opcional) — PENDIENTE | SINCRONIZADO
- `page` (default 0), `size` (default 50)

**Response 200:** Página de SensorReadingResponse

---

### GET /api/edge/readings/pending
Lista lecturas pendientes de sincronizar con el cloud.
Usado por `edge-sync` para obtener datos a enviar.

**Response 200:** Lista de SensorReadingResponse

---

### PUT /api/edge/readings/sync-batch
Marca un lote de lecturas como sincronizadas.
Llamado por `edge-sync` tras enviar al cloud.

**Request Body:**
```json
["ulid1", "ulid2", "ulid3"]
```

**Response 200:**
```json
{ "marcadas": 3 }
```

---

### GET /api/edge/readings/stats
Estadísticas de ingesta del edge.

**Response 200:**
```json
{
  "totalLecturas": 1250,
  "pendientesSincronizacion": 45,
  "ultimaLectura": "2026-06-01T10:00:00",
  "lecturasPorTipo": {
    "HUMEDAD_SUELO": 320,
    "TEMPERATURA": 320,
    "HUMEDAD_AIRE": 320,
    "LLUVIA": 290
  }
}
```

---

## Estructura de Paquetes

```
es.upv.ditmar.agricloud.edge.ingestion/
├── EdgeIngestionApplication.java
├── config/
│   └── MqttIngestionConfig.java    — configura canal MQTT entrada (Mosquitto)
├── mqtt/
│   └── SensorReadingListener.java  — recibe mensajes MQTT, parsea y llama IngestionService
├── controller/
│   └── EdgeReadingController.java  — endpoints /api/edge/readings/**
├── service/
│   ├── IngestionService.java       — valida y persiste lecturas en TimescaleDB
│   └── ValidationService.java     — valida rangos de valores por tipo de sensor
├── repository/
│   └── SensorReadingRepository.java — findBySyncEstado, findByParcelaId, markAsSynced
├── model/
│   ├── SensorReading.java
│   ├── TipoSensor.java
│   └── SyncEstado.java
└── dto/
    ├── SensorReadingDto.java       — payload MQTT deserializado: valor, unidad, timestamp
    ├── SensorReadingResponse.java  — respuesta REST completa
    └── EdgeStatsResponse.java      — estadísticas de ingesta
```

---

## Flujo de Ingesta

```
Mosquitto → SensorReadingListener.onMessage()
                ↓
    Parsear tópico → extraer tenantId, fincaId, parcelaId, deviceId, tipoSensor
                ↓
    Parsear payload JSON → SensorReadingDto
                ↓
    ValidationService.validate() → ¿valor en rango?
    ├── NO → loguear y descartar
    └── SÍ → IngestionService.ingest()
                ↓
    Persistir SensorReading en TimescaleDB (syncEstado = PENDIENTE)
```

---

## Rangos de Validación por Tipo de Sensor

| TipoSensor | Mínimo | Máximo | Unidad |
|---|---|---|---|
| HUMEDAD_SUELO | 0.0 | 100.0 | % |
| TEMPERATURA | -20.0 | 60.0 | °C |
| HUMEDAD_AIRE | 0.0 | 100.0 | % |
| LLUVIA | 0.0 | 500.0 | mm |

---

## Reglas de Negocio

1. **Store-and-forward** — las lecturas se almacenan siempre, independientemente de la conectividad con el cloud
2. **Validación de rangos** — lecturas fuera de rango se descartan con log de advertencia
3. **ULID** — todos los IDs generados con `UlidCreator.getUlid().toString()` via `@PrePersist`
4. **TimescaleDB hypertable** — `sensor_readings` debe crearse como hypertable particionada por `timestamp`
5. **Retención** — las lecturas sincronizadas pueden eliminarse tras 7 días para no saturar el disco del edge

---

## Nota TimescaleDB

Crear la hypertable manualmente tras el primer arranque:
```sql
SELECT create_hypertable('sensor_readings', 'timestamp');
```

---

## application.yaml

```yaml
server:
  port: 9081

spring:
  application:
    name: edge-ingestion
  datasource:
    url: jdbc:postgresql://${DB_HOST:localhost}:${DB_PORT:5433}/${DB_NAME:agricloud_edge}
    username: ${DB_USER:tsedgeuser}
    password: ${DB_PASSWORD:changeme}
    driver-class-name: org.postgresql.Driver
  jpa:
    hibernate:
      ddl-auto: update
    show-sql: false
    properties:
      hibernate:
        dialect: org.hibernate.dialect.PostgreSQLDialect

mqtt:
  broker:
    url: ${MQTT_BROKER_URL:tcp://localhost:1883}
    client-id: edge-ingestion-${random.uuid}
    username: ${MQTT_USERNAME:}
    password: ${MQTT_PASSWORD:}
  topics:
    sensor: /field/#

management:
  endpoints:
    web:
      exposure:
        include: health,info,metrics
  endpoint:
    health:
      show-details: always

logging:
  level:
    es.upv.ditmar: DEBUG
    org.springframework.integration.mqtt: INFO
    org.hibernate.SQL: DEBUG
```
