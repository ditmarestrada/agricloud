# CLAUDE.md — Edge Ingestion Service

## Descripción

Primer punto de entrada de datos en la capa edge.
Se suscribe a Mosquitto (MQTT local) y recibe todas las lecturas individuales
de sensores del campo. Valida, normaliza y almacena en TimescaleDB local.
Implementa el patrón **store-and-forward** — guarda lecturas aunque no haya
conectividad con el cloud.

Tras persistir cada lectura, publica un evento MQTT interno para que
Edge AI reaccione en tiempo real.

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
    <!-- MQTT — suscripción a Mosquitto local (entrada) + publicación interna (salida) -->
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
    private String unidad; // % | °C | mm

    @Column(name = "occurred_at", nullable = false)
    private Instant occurredAt; // momento de la lectura en campo (UTC)

    @Column(name = "created_at", nullable = false)
    private Instant createdAt; // momento de ingesta en el edge (UTC)

    @Enumerated(EnumType.STRING)
    @Column(name = "sync_estado", nullable = false)
    private SyncEstado syncEstado; // PENDIENTE | SINCRONIZADO

    @PrePersist
    public void prePersist() {
        if (this.id == null) {
            this.id = UlidCreator.getUlid().toString();
        }
        this.createdAt = Instant.now();
        if (this.occurredAt == null) {
            this.occurredAt = this.createdAt;
        }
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

## Tópicos MQTT

### Suscrito (entrada — Mosquitto local):
```
field/{tenantId}/{fincaId}/{parcelaId}/sensor/{deviceId}/{tipoSensor}
```
**Sin leading slash** — Mosquitto por defecto no usa `/` inicial.

Ejemplo:
```
field/tenant-01/finca-01/parcela-01/sensor/SENSOR-01/soil_moisture
Payload: {"valor": 35.2, "unidad": "%", "occurredAt": "2026-06-01T10:00:00Z"}
```

Suscripción wildcard:
```
field/#
```

### Publica (salida — Mosquitto interno hacia Edge AI):
```
edge/internal/{tenantId}/{parcelaId}/reading/new
```

Payload publicado:
```json
{
  "tenantId": "tenant-01",
  "fincaId": "finca-01",
  "parcelaId": "parcela-01",
  "deviceId": "SENSOR-01",
  "tipoSensor": "HUMEDAD_SUELO",
  "valor": 35.2,
  "unidad": "%",
  "occurredAt": "2026-06-01T10:00:00Z"
}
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
    ├── NO → loguear advertencia y descartar
    └── SÍ →
                ↓
    IngestionService.ingest()
    → Persistir SensorReading en TimescaleDB (syncEstado = PENDIENTE)
                ↓
    InternalEventPublisher.publish()
    → Publica en Mosquitto: edge/internal/{tenantId}/{parcelaId}/reading/new
```

**Importante:** la publicación del evento interno ocurre **después** de persistir —
garantiza que Edge AI nunca procesa una lectura que no está en BD.

---

## Rangos de Validación por Tipo de Sensor

| TipoSensor | Mínimo | Máximo | Unidad |
|---|---|---|---|
| HUMEDAD_SUELO | 0.0 | 100.0 | % |
| TEMPERATURA | -20.0 | 60.0 | °C |
| HUMEDAD_AIRE | 0.0 | 100.0 | % |
| LLUVIA | 0.0 | 500.0 | mm |

---

## Endpoints REST

### GET /api/edge/readings
Lista lecturas almacenadas localmente.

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
Lista lecturas pendientes de sincronizar.
Usado por Edge Sync para obtener datos a enviar al cloud.

**Response 200:** Lista de SensorReadingResponse

---

### PUT /api/edge/readings/sync-batch
Marca un lote de lecturas como sincronizadas.
Llamado por Edge Sync tras enviar al cloud.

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
Estadísticas de ingesta.

**Response 200:**
```json
{
  "totalLecturas": 1250,
  "pendientesSincronizacion": 45,
  "ultimaLectura": "2026-06-01T10:00:00Z",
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
│   └── MqttIngestionConfig.java        — dos canales MQTT: entrada (field/#) y salida (edge/internal/...)
├── mqtt/
│   ├── SensorReadingListener.java      — recibe mensajes MQTT entrada, parsea, llama IngestionService
│   └── InternalEventPublisher.java     — publica evento individual a edge/internal/.../reading/new
├── controller/
│   └── EdgeReadingController.java      — endpoints /api/edge/readings/**
├── service/
│   ├── IngestionService.java           — valida, persiste y dispara publicación evento interno
│   └── ValidationService.java         — valida rangos de valores por tipo de sensor
├── repository/
│   └── SensorReadingRepository.java   — findBySyncEstado, findByParcelaId, markAsSynced
├── model/
│   ├── SensorReading.java
│   ├── TipoSensor.java
│   └── SyncEstado.java
└── dto/
    ├── SensorReadingDto.java           — payload MQTT deserializado: valor, unidad, timestamp
    ├── SensorReadingResponse.java      — respuesta REST completa
    ├── InternalReadingEvent.java       — payload publicado al tópico interno
    └── EdgeStatsResponse.java          — estadísticas de ingesta
```

---

## Configuración MQTT (MqttIngestionConfig)

Requiere **dos canales MQTT** sobre el mismo broker Mosquitto local:
- **Canal entrada** — `MqttPahoMessageDrivenChannelAdapter` suscrito a `field/#`
- **Canal salida** — `MqttPahoMessageHandler` para publicar a `edge/internal/...`

```java
// Canal entrada
@Bean
public MessageProducerSupport mqttInboundAdapter(MqttPahoClientFactory factory) {
    MqttPahoMessageDrivenChannelAdapter adapter =
        new MqttPahoMessageDrivenChannelAdapter(clientId, factory, "field/#");
    adapter.setOutputChannel(mqttInputChannel());
    return adapter;
}

// Canal salida
@Bean
@ServiceActivator(inputChannel = "mqttOutputChannel")
public MessageHandler mqttOutboundHandler(MqttPahoClientFactory factory) {
    return new MqttPahoMessageHandler(clientId + "-pub", factory);
}
```

---

## Reglas de Negocio

1. **Store-and-forward** — las lecturas se almacenan siempre, independientemente de la conectividad con el cloud
2. **Validación de rangos** — lecturas fuera de rango se descartan con log de advertencia; nunca se persisten ni se propagan
3. **Evento interno tras persistencia** — `InternalEventPublisher` solo publica si `IngestionService.ingest()` completó con éxito
4. **Sin leading slash en tópicos** — Mosquitto no usa `/` inicial; los tópicos empiezan directamente con `field/` y `edge/`
5. **ULID** — generado en `@PrePersist`, nunca `@GeneratedValue`
6. **TimescaleDB hypertable** — `sensor_readings` particionada por `created_at`; ejecutar tras primer arranque:
```sql
SELECT create_hypertable('sensor_readings', 'created_at');
```
7. **Retención** — lecturas con `syncEstado=SINCRONIZADO` pueden eliminarse tras 7 días para no saturar el disco edge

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
        jdbc:
          time_zone: UTC

mqtt:
  broker:
    url: ${MQTT_BROKER_URL:tcp://localhost:1883}
    client-id: edge-ingestion-${random.uuid}
    username: ${MQTT_USERNAME:}
    password: ${MQTT_PASSWORD:}
  topics:
    sensor-input: field/#
    internal-output: edge/internal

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
```
