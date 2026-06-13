# CLAUDE.md — Edge AI Service

## Descripción

Núcleo de inteligencia local del sistema edge.
Opera de forma completamente autónoma sin necesidad de conectividad exterior.

Tiene **dos responsabilidades claramente separadas**:

1. **Tiempo real (event-driven)** — reacciona a cada lectura MQTT individual,
   ejecuta TFLite y toma decisiones de riego
2. **Periódico (scheduler)** — calcula agregados horarios desde un acumulador
   en memoria y resúmenes diarios desde TimescaleDB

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
    <!-- MQTT — suscripción a eventos internos + publicación comandos actuador y alertas -->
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
    <!-- TFLite — inferencia local de riego -->
    <!-- Descomentar en Fase 4 cuando esté disponible en Maven Central -->
    <!-- <dependency>
        <groupId>com.google.ai.edge.litert</groupId>
        <artifactId>litert</artifactId>
        <version>1.0.1</version>
    </dependency> -->
</dependencies>
```

---

## Tópicos MQTT

### Suscrito (entrada — Mosquitto interno desde Edge Ingestion):
```
edge/internal/{tenantId}/{parcelaId}/reading/new
```
Wildcard de suscripción:
```
edge/internal/#
```

### Publica (salida — Mosquitto):

**Comando a actuador:**
```
field/{tenantId}/{fincaId}/{parcelaId}/actuator/{deviceId}/command
```
Payload:
```json
{
  "accion": "RIEGO_ON",
  "duracionMinutos": 25,
  "occurredAt": "2026-06-01T10:00:00Z"
}
```

**Alerta crítica hacia Edge Sync:**
```
edge/internal/{tenantId}/{parcelaId}/alert/critical
```
Payload:
```json
{
  "tenantId": "tenant-01",
  "parcelaId": "parcela-01",
  "deviceId": "SENSOR-01",
  "tipoSensor": "HUMEDAD_SUELO",
  "valor": 12.3,
  "decision": "CRITICO",
  "occurredAt": "2026-06-01T10:00:00Z"
}
```

---

## Modelo de Datos

### Entidad: EdgeAlert

```java
@Entity
@Table(name = "edge_alerts")
public class EdgeAlert {
    @Id
    @Column(name = "id", updatable = false, nullable = false)
    private String id; // ULID

    @Column(name = "tenant_id", nullable = false)
    private String tenantId;

    @Column(name = "parcela_id", nullable = false)
    private String parcelaId;

    @Column(name = "device_id", nullable = false)
    private String deviceId;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_sensor", nullable = false)
    private TipoSensor tipoSensor;

    @Column(nullable = false)
    private Double valor; // valor que disparó la alerta

    @Column(nullable = false)
    private Double confianza; // score TFLite (0.0 - 1.0)

    @Column(name = "accion_tomada")
    private String accionTomada; // RIEGO_ON | NOTIFICACION

    @Column(name = "occurred_at", nullable = false)
    private Instant occurredAt; // momento de la lectura en campo (UTC)

    @Enumerated(EnumType.STRING)
    @Column(name = "sync_estado", nullable = false)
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

    @Column(name = "period_start", nullable = false)
    private Instant periodStart; // truncada a la hora exacta

    @Column(name = "valor_medio", nullable = false)
    private Double valorMedio;

    @Column(name = "valor_minimo", nullable = false)
    private Double valorMinimo;

    @Column(name = "valor_maximo", nullable = false)
    private Double valorMaximo;

    @Column(name = "num_lecturas", nullable = false)
    private Integer numLecturas;

    @Enumerated(EnumType.STRING)
    @Column(name = "sync_estado", nullable = false)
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

    @Column(name = "dat_start", nullable = false)
    private Instant dayStart;

    @Column(name = "humedad_media")
    private Double humedadMedia;

    @Column(name = "temperatura_media")
    private Double temperaturaMedia;

    @Column(name = "lecturas_recibidas")
    private Integer lecturasRecibidas;

    @Column(name = "alertas_criticas")
    private Integer alertasCriticas;

    @Column(name = "riegos_ejecutados")
    private Integer riegosEjecutados;

    @Enumerated(EnumType.STRING)
    @Column(name = "sync_estado", nullable = false)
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
public enum TipoSensor {
    HUMEDAD_SUELO, TEMPERATURA, HUMEDAD_AIRE, LLUVIA
}

public enum DecisionRiego {
    CRITICO,   // TFLite: riego urgente + alerta al cloud
    REGAR,     // TFLite: riego normal
    NO_REGAR   // TFLite: no actuar
}

public enum SyncEstado {
    PENDIENTE, SINCRONIZADO
}
```

---

## Acumulador en Memoria (ParcelaAccumulator)

Clase que acumula estadísticas por parcela y tipo de sensor durante una hora.
Almacenada en `ConcurrentHashMap` — accedida desde el thread MQTT y el thread scheduler.

```java
// Estructura del acumulador
// Map<parcelaId, Map<TipoSensor, SensorAccumulator>>
ConcurrentHashMap<String, Map<TipoSensor, SensorAccumulator>> acumulador;

// SensorAccumulator:
public class SensorAccumulator {
    private double suma = 0.0;
    private double min = Double.MAX_VALUE;
    private double max = Double.MIN_VALUE;
    private int count = 0;
    private String tenantId;
    private String parcelaId;

    public synchronized void add(double valor) {
        suma += valor;
        min = Math.min(min, valor);
        max = Math.max(max, valor);
        count++;
    }

    public double getMedia() { return count > 0 ? suma / count : 0.0; }
    public void reset() { suma = 0; min = Double.MAX_VALUE; max = Double.MIN_VALUE; count = 0; }
}
```

**Nota:** `add()` es `synchronized` para thread-safety entre el thread MQTT y el scheduler.

---

## Flujo Tiempo Real (RESPONSABILIDAD 1)

```
edge/internal/{tenantId}/{parcelaId}/reading/new
        ↓
InternalReadingListener.onMessage()
        ↓
1. Acumula en SensorAccumulator (memoria)

2. InferenceEngine.run(lectura)
   → TFLite ejecuta con la lectura individual
   → output: DecisionRiego + confianza + duracionMinutos

3. switch(decision):
   CRITICO →
       EdgeAlert guardado en BD (syncEstado=PENDIENTE)
       ActuatorCommandPublisher.publish(RIEGO_ON, duracion)
       AlertPublisher.publish(edge/internal/.../alert/critical)

   REGAR →
       ActuatorCommandPublisher.publish(RIEGO_ON, duracion)

   NO_REGAR →
       no action
```

---

## Flujo Periódico (RESPONSABILIDAD 2)

```
@Scheduled cada hora (HourlyAggregateScheduler):
        ↓
Por cada parcela en el acumulador:
    Por cada TipoSensor:
        HourlyAggregate aggregate = new HourlyAggregate(
            media = accumulator.getMedia(),
            min   = accumulator.getMin(),
            max   = accumulator.getMax(),
            count = accumulator.getCount(),
            periodStart  = Instant.now().truncatedTo(ChronoUnit.HOURS)
        )
        hourlyAggregateRepository.save(aggregate)
        accumulator.reset()  ← limpia para la siguiente hora

@Scheduled cada día a las 23:55 (DailySummaryScheduler):
        ↓
Por cada parcela:
    Lee hourly_aggregates WHERE dayStart = hoy
    Calcula:
        humedadMedia       = AVG de todos los hourly de humedad
        temperaturaMedia   = AVG de todos los hourly de temperatura
        lecturasRecibidas  = SUM de numLecturas
        alertasCriticas    = COUNT de edge_alerts WHERE dayStart = hoy
        riegosEjecutados   = COUNT de IrrigationDecision WHERE dayStart = hoy
    DailySummary guardado en BD (syncEstado=PENDIENTE)
```

**Nota sobre health_index:** No se calcula en el edge. El cloud lo calcula
cuando recibe el DailySummary — tiene acceso a los umbrales configurados
en Device Service y más capacidad de cómputo.

---

## Flujo TFLite (Fase 4)

```java
// InferenceEngine.java
public IrrigationResult run(double valor, TipoSensor tipoSensor) {
    // Input tensor [1, 4]: valor actual del sensor recibido
    // Los demás valores se rellenan con 0.0 si no están disponibles
    float[][] input = {{
        (float) valor,
        (float) tipoSensor.ordinal(),  // codificación del tipo
        (float) LocalTime.now().getHour(),
        0.0f  // reservado para versiones futuras del modelo
    }};

    // Output tensor [1, 3]: probabilidades [CRITICO, REGAR, NO_REGAR]
    float[][] output = new float[1][3];
    interpreter.run(input, output);

    // La clase con mayor probabilidad es la decisión
    int maxIdx = argmax(output[0]);
    DecisionRiego decision = DecisionRiego.values()[maxIdx];
    double confianza = output[0][maxIdx];

    return new IrrigationResult(decision, confianza, estimarDuracion(output));
}
```

**Fallback antes de Fase 4:** Si TFLite no está disponible, `InferenceEngine`
usa reglas heurísticas simples:
```java
if (tipoSensor == HUMEDAD_SUELO && valor < 20.0) return CRITICO;
if (tipoSensor == HUMEDAD_SUELO && valor < 35.0) return REGAR;
return NO_REGAR;
```

---

## Endpoints REST

### GET /api/edge/ai/alerts
Lista alertas críticas con filtros.

**Query params:** `parcelaId`, `syncEstado`, `desde`, `hasta`, `page`, `size`

**Response 200:** Página de EdgeAlertResponse

---

### GET /api/edge/ai/aggregates/hourly
Lista agregados horarios pendientes de sincronizar.

**Query params:** `parcelaId`, `syncEstado`

**Response 200:** Lista de HourlyAggregateResponse

---

### GET /api/edge/ai/summaries/daily
Lista resúmenes diarios pendientes de sincronizar.

**Query params:** `parcelaId`, `syncEstado`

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
  "inferenceCount": 1250,
  "fallbackActivo": false
}
```

---

### POST /api/edge/ai/model/reload
Recarga el modelo TFLite desde disco tras una actualización OTA.
Llamado por Edge Sync después de desplegar un nuevo modelo.

**Response 200:** ModelStatusResponse actualizado

---

## Estructura de Paquetes

```
es.upv.ditmar.agricloud.edge.ai/
├── EdgeAiApplication.java
├── config/
│   └── MqttAiConfig.java                   — canal entrada (edge/internal/#) + canal salida (field/... y edge/internal/.../alert)
├── mqtt/
│   ├── InternalReadingListener.java         — recibe edge/internal/.../reading/new → orquesta inferencia
│   ├── ActuatorCommandPublisher.java        — publica RIEGO_ON/OFF al actuador
│   └── AlertPublisher.java                  — publica alerta crítica a edge/internal/.../alert/critical
├── inference/
│   ├── InferenceEngine.java                 — ejecuta TFLite o fallback heurístico
│   ├── IrrigationResult.java                — resultado: DecisionRiego + confianza + duracion
│   └── IrrigationDecisionService.java       — orquesta: inferencia → guarda EdgeAlert → publica MQTT
├── tflite/
│   ├── TfliteModelLoader.java               — carga el modelo .tflite desde disco
│   └── ModelManagementService.java          — gestiona versión activa, recarga OTA
├── accumulator/
│   ├── ParcelaAccumulator.java              — ConcurrentHashMap<parcelaId, Map<TipoSensor, SensorAccumulator>>
│   └── SensorAccumulator.java               — suma, min, max, count + reset()
├── scheduler/
│   ├── HourlyAggregateScheduler.java        — @Scheduled cada hora → vacía acumulador → guarda HourlyAggregate
│   └── DailySummaryScheduler.java           — @Scheduled 23:55 → lee hourly_aggregates → guarda DailySummary
├── controller/
│   └── EdgeAiController.java                — endpoints /api/edge/ai/**
├── repository/
│   ├── EdgeAlertRepository.java
│   ├── HourlyAggregateRepository.java
│   └── DailySummaryRepository.java
├── model/
│   ├── EdgeAlert.java
│   ├── HourlyAggregate.java
│   ├── DailySummary.java
│   ├── TipoSensor.java
│   ├── DecisionRiego.java
│   └── SyncEstado.java
└── dto/
    ├── InternalReadingEvent.java            — payload recibido del tópico interno
    ├── EdgeAlertResponse.java
    ├── HourlyAggregateResponse.java
    ├── DailySummaryResponse.java
    └── ModelStatusResponse.java
```

---

## Reglas de Negocio

1. **Autonomía total** — TFLite y el acumulador funcionan sin conexión al cloud
2. **Una inferencia por lectura individual** — no espera múltiples sensores; TFLite ejecuta con cada lectura que llega
3. **Acumulador thread-safe** — `SensorAccumulator.add()` es `synchronized`; `ParcelaAccumulator` usa `ConcurrentHashMap`
4. **Reset del acumulador tras guardar** — `HourlyAggregateScheduler` llama `reset()` en cada `SensorAccumulator` después de persistir el agregado
5. **EdgeAlert persiste antes de publicar MQTT** — garantiza que Edge Sync puede recuperar alertas perdidas durante offline
6. **Fallback heurístico** — si el modelo `.tflite` no está disponible al arrancar, `InferenceEngine` usa reglas simples hasta que Edge Sync despliega el modelo OTA
7. **Health index en el cloud** — `DailySummary` no incluye `healthIndex`; lo calcula el cloud al recibir el resumen
8. **ULID** — generado en `@PrePersist`, nunca `@GeneratedValue`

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
        jdbc:
          time_zone: UTC

mqtt:
  broker:
    url: ${MQTT_BROKER_URL:tcp://localhost:1883}
    client-id: edge-ai-${random.uuid}
    username: ${MQTT_USERNAME:}
    password: ${MQTT_PASSWORD:}
  topics:
    internal-input: edge/internal/#
    actuator-command: field/{tenantId}/{fincaId}/{parcelaId}/actuator/{deviceId}/command
    alert-output: edge/internal/{tenantId}/{parcelaId}/alert/critical

tflite:
  model-path: ${TFLITE_MODEL_PATH:/models/irrigation-v1.tflite}
  inference-threshold: ${INFERENCE_THRESHOLD:0.7}

scheduling:
  hourly-cron: "0 0 * * * *"    # cada hora en punto
  daily-cron: "0 55 23 * * *"   # cada día a las 23:55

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
