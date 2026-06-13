# CLAUDE.md — Edge AI Service

## Descripción

Ejecuta inferencia TFLite de forma completamente autónoma sobre las lecturas
almacenadas por `edge-ingestion`. Toma decisiones de riego sin depender
de conectividad con el cloud. También calcula tendencias horarias e índices
de salud diarios por parcela.

**Puerto:** 9082
**Paquete base:** `es.upv.ditmar.agricloud.edge.ai`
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
    <!-- MQTT para publicar comandos a actuadores -->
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
    <!-- TFLite — añadir en Fase 4 cuando esté disponible en Maven -->
    <!-- <dependency>
        <groupId>com.google.ai.edge.litert</groupId>
        <artifactId>litert</artifactId>
        <version>1.0.1</version>
    </dependency> -->
</dependencies>
```

---

## Modelo de Datos

### Entidad: IrrigationDecision

```java
@Entity
@Table(name = "irrigation_decisions")
public class IrrigationDecision {
    @Id
    @Column(name = "id", updatable = false, nullable = false)
    private String id; // ULID

    @Column(name = "tenant_id", nullable = false)
    private String tenantId;

    @Column(name = "parcela_id", nullable = false)
    private String parcelaId;

    @Column(name = "device_id", nullable = false)
    private String deviceId; // actuador al que se envía el comando

    @Column(name = "regar", nullable = false)
    private Boolean regar;

    @Column(name = "duracion_minutos")
    private Integer duracionMinutos;

    @Column(name = "confianza", nullable = false)
    private Double confianza; // score del modelo (0.0 - 1.0)

    // Inputs usados para la inferencia
    @Column(name = "humedad_suelo_input")
    private Double humedadSueloInput;

    @Column(name = "temperatura_input")
    private Double temperaturaInput;

    @Column(name = "hora_dia_input")
    private Double horaDiaInput;

    @Column(name = "tendencia_humedad_input")
    private Double tendenciaHumedadInput; // -1.0 bajando | 0.0 estable | 1.0 subiendo

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @PrePersist
    public void prePersist() {
        if (this.id == null) {
            this.id = UlidCreator.getUlid().toString();
        }
        this.createdAt = LocalDateTime.now();
    }
}
```

### Entidad: HourlyAggregate

```java
@Entity
@Table(name = "hourly_aggregates")
public class HourlyAggregate {
    @Id
    @Column(name = "id", updatable = false, nullable = false)
    private String id; // ULID

    @Column(name = "tenant_id", nullable = false)
    private String tenantId;

    @Column(name = "parcela_id", nullable = false)
    private String parcelaId;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_sensor", nullable = false)
    private TipoSensor tipoSensor;

    @Column(name = "hora", nullable = false)
    private LocalDateTime hora; // truncada a la hora

    @Column(name = "valor_medio", nullable = false)
    private Double valorMedio;

    @Column(name = "valor_minimo", nullable = false)
    private Double valorMinimo;

    @Column(name = "valor_maximo", nullable = false)
    private Double valorMaximo;

    @Column(name = "num_lecturas", nullable = false)
    private Integer numLecturas;

    @Column(name = "tendencia")
    private Double tendencia; // pendiente de regresión lineal

    @Enumerated(EnumType.STRING)
    @Column(name = "direccion_tendencia")
    private DireccionTendencia direccionTendencia; // RISING | STABLE | FALLING

    @Column(name = "sync_estado", nullable = false)
    @Enumerated(EnumType.STRING)
    private SyncEstado syncEstado; // PENDIENTE | SINCRONIZADO

    @PrePersist
    public void prePersist() {
        if (this.id == null) {
            this.id = UlidCreator.getUlid().toString();
        }
        this.syncEstado = SyncEstado.PENDIENTE;
    }
}
```

### Entidad: DailySummary

```java
@Entity
@Table(name = "daily_summaries")
public class DailySummary {
    @Id
    @Column(name = "id", updatable = false, nullable = false)
    private String id; // ULID

    @Column(name = "tenant_id", nullable = false)
    private String tenantId;

    @Column(name = "parcela_id", nullable = false)
    private String parcelaId;

    @Column(name = "fecha", nullable = false)
    private LocalDate fecha;

    @Column(name = "health_index", nullable = false)
    private Double healthIndex; // score 0-100

    @Column(name = "tiempo_humedad_normal_pct")
    private Double tiempoHumedadNormalPct; // % del día en rango normal

    @Column(name = "tiempo_temperatura_normal_pct")
    private Double tiempoTemperaturaNormalPct;

    @Column(name = "lecturas_esperadas")
    private Integer lecturasEsperadas;

    @Column(name = "lecturas_recibidas")
    private Integer lecturasRecibidas;

    @Column(name = "alertas_criticas")
    private Integer alertasCriticas;

    @Column(name = "riegos_ejecutados")
    private Integer riegosEjecutados;

    @Column(name = "sync_estado", nullable = false)
    @Enumerated(EnumType.STRING)
    private SyncEstado syncEstado; // PENDIENTE | SINCRONIZADO

    @PrePersist
    public void prePersist() {
        if (this.id == null) {
            this.id = UlidCreator.getUlid().toString();
        }
        this.syncEstado = SyncEstado.PENDIENTE;
    }
}
```

### Enums

```java
public enum DireccionTendencia { RISING, STABLE, FALLING }
public enum SyncEstado { PENDIENTE, SINCRONIZADO }
```

---

## Estructura de Paquetes

```
es.upv.ditmar.agricloud.edge.ai/
├── EdgeAiApplication.java
├── config/
│   └── MqttAiConfig.java               — configura canal MQTT salida (comandos actuador)
├── tflite/
│   ├── TfliteModelLoader.java          — carga el modelo .tflite desde disco
│   └── InferenceEngine.java            — ejecuta inferencia con el modelo cargado
├── inference/
│   └── IrrigationDecisionService.java  — orquesta inferencia: lee datos → llama TFLite → decide → guarda → publica
├── aggregation/
│   ├── TrendCalculator.java            — regresión lineal simple sobre serie de valores
│   └── HealthIndexCalculator.java      — calcula score 0-100 de salud de la parcela
├── mqtt/
│   └── ActuatorCommandPublisher.java   — publica RIEGO_ON/OFF al tópico del actuador
├── scheduler/
│   ├── InferenceScheduler.java         — @Scheduled cada 5 min → ejecuta inferencia por parcela
│   ├── HourlyAggregateScheduler.java   — @Scheduled cada hora → calcula HourlyAggregate
│   └── DailySummaryScheduler.java      — @Scheduled cada día a las 23:55 → calcula DailySummary
├── controller/
│   └── EdgeAiController.java           — endpoints /api/edge/ai/**
├── service/
│   └── ModelManagementService.java     — gestiona la carga/recarga del modelo TFLite
├── repository/
│   ├── IrrigationDecisionRepository.java
│   ├── HourlyAggregateRepository.java
│   └── DailySummaryRepository.java
├── model/
│   ├── IrrigationDecision.java
│   ├── HourlyAggregate.java
│   ├── DailySummary.java
│   ├── DireccionTendencia.java
│   └── SyncEstado.java
└── dto/
    ├── IrrigationDecisionResponse.java
    ├── HourlyAggregateResponse.java
    ├── DailySummaryResponse.java
    └── ModelStatusResponse.java        — versión del modelo activo, fecha de carga
```

---

## Endpoints REST

### GET /api/edge/ai/decisions
Lista decisiones de riego recientes.

**Query params:** `parcelaId`, `desde`, `hasta`, `page`, `size`

**Response 200:** Página de IrrigationDecisionResponse

---

### GET /api/edge/ai/aggregates/hourly
Lista agregados horarios pendientes de sincronizar.

**Response 200:** Lista de HourlyAggregateResponse

---

### GET /api/edge/ai/summaries/daily
Lista resúmenes diarios pendientes de sincronizar.

**Response 200:** Lista de DailySummaryResponse

---

### GET /api/edge/ai/model/status
Estado del modelo TFLite cargado.

**Response 200:**
```json
{
  "version": "v1.0.0",
  "filePath": "/models/irrigation-v1.tflite",
  "loadedAt": "2026-06-01T10:00:00",
  "inferenceCount": 1250
}
```

---

### POST /api/edge/ai/model/reload
Recarga el modelo TFLite desde disco (tras una actualización OTA).

**Response 200:** ModelStatusResponse actualizado

---

## Flujo de Inferencia

```
InferenceScheduler (@Scheduled cada 5 min)
        ↓
Por cada parcela activa:
    1. Leer últimas lecturas de sensor_readings (TimescaleDB)
    2. TrendCalculator.calculate(serie humedad últimas 2h) → tendencia
    3. InferenceEngine.run(humedad, temperatura, hora, tendencia)
        ↓ (TFLite)
    4. ¿confianza > threshold (0.7)?
        ├── NO → no regar, guardar decisión
        └── SÍ → regar
                ↓
    5. IrrigationDecision guardada en BD
    6. ActuatorCommandPublisher.publish(RIEGO_ON, duracionMinutos)
        ↓
    MQTT → /field/{tenantId}/{fincaId}/{parcelaId}/actuator/{deviceId}/command
```

---

## Flujo TFLite (Fase 4)

```java
// InferenceEngine.java — implementar en Fase 4
public IrrigationResult run(float humedadSuelo, float temperatura,
                             float horaDia, float tendenciaHumedad) {
    // Preparar tensor de entrada [1, 4]
    float[][] input = {{humedadSuelo, temperatura, horaDia, tendenciaHumedad}};

    // Ejecutar inferencia
    float[][] output = new float[1][2]; // [regar, duracionMinutos]
    interpreter.run(input, output);

    return new IrrigationResult(output[0][0] > threshold, (int) output[0][1], output[0][0]);
}
```

---

## Cálculo de Tendencia (TrendCalculator)

Regresión lineal simple sobre los últimos N valores:
```
y = mx + b
tendencia = m (pendiente)
```
- `m > 0.1` → RISING
- `m < -0.1` → FALLING
- `-0.1 ≤ m ≤ 0.1` → STABLE

---

## Cálculo Health Index (HealthIndexCalculator)

Score 0-100 compuesto por:
- **40%** — tiempo en rango normal de humedad (0-100%)
- **30%** — tiempo en rango normal de temperatura (0-100%)
- **20%** — calidad de datos (lecturas recibidas / lecturas esperadas)
- **10%** — penalización por alertas críticas (-10 por cada alerta)

---

## Reglas de Negocio

1. **Autonomía total** — la inferencia funciona sin conexión al cloud
2. **Threshold configurable** — `tflite.inference-threshold` define el mínimo de confianza para regar
3. **Una decisión por parcela cada 5 min** — evita riegos excesivos
4. **TFLite pendiente Fase 4** — mientras tanto, usar reglas heurísticas simples como fallback
5. **ULID** — todos los IDs generados con `UlidCreator.getUlid().toString()` via `@PrePersist`

---

## application.yaml

```yaml
server:
  port: 9082

spring:
  application:
    name: edge-ai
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
    client-id: edge-ai-${random.uuid}
    username: ${MQTT_USERNAME:}
    password: ${MQTT_PASSWORD:}
  topics:
    actuator-command: /field/{tenantId}/{fincaId}/{parcelaId}/actuator/{deviceId}/command

tflite:
  model-path: ${TFLITE_MODEL_PATH:/models/irrigation-v1.tflite}
  inference-threshold: ${INFERENCE_THRESHOLD:0.7}

management:
  endpoints:
    web:
      exposure:
        include: health,info
  endpoint:
    health:
      show-details: always

logging:
  level:
    es.upv.ditmar: DEBUG
    org.springframework.integration.mqtt: INFO
```
