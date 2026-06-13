# CLAUDE.md — Edge Sync Service

## Descripción

Puente entre la capa edge y la capa cloud.
Monitoriza la conectividad y sincroniza datos de forma selectiva e inteligente.
También gestiona la recepción y despliegue de modelos TFLite via OTA.

**Tres canales de sincronización:**
- **Tiempo real** — alertas críticas via MQTT interno → EMQX cloud inmediatamente
- **Horario** — agregados estadísticos cada hora desde TimescaleDB → EMQX cloud
- **Diario** — resúmenes diarios cada día desde TimescaleDB → EMQX cloud

**Puerto:** 9083
**Paquete base:** `es.upv.ditmar.agricloud.edge.sync`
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
    <!-- MQTT — dos conexiones: Mosquitto local + EMQX cloud -->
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

## Tópicos MQTT

### Suscrito en Mosquitto local (alertas críticas desde Edge AI):
```
edge/internal/{tenantId}/{parcelaId}/alert/critical
```
Wildcard:
```
edge/internal/+/+/alert/critical
```

### Publica en EMQX cloud:
```
/edge/{tenantId}/alerts/critical       ← alertas en tiempo real
/edge/{tenantId}/aggregates/hourly     ← cada hora
/edge/{tenantId}/summary/daily         ← cada día
```

### Suscrito en EMQX cloud (OTA):
```
/cloud/{tenantId}/model/update         ← notificación nueva versión TFLite
/cloud/{tenantId}/model/deploy         ← despliegue forzado
```

---

## Modelo de Datos

### Entidad: SyncLog

```java
@Entity
@Table(name = "sync_logs")
public class SyncLog {
    @Id
    @Column(name = "id", updatable = false, nullable = false)
    private String id; // ULID

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_sync", nullable = false)
    private TipoSync tipoSync; // ALERT | HOURLY | DAILY | OTA | CONNECTIVITY

    @Enumerated(EnumType.STRING)
    @Column(name = "estado", nullable = false)
    private SyncLogEstado estado; // INICIADO | COMPLETADO | FALLIDO

    @Column(name = "registros_enviados")
    private Integer registrosEnviados;

    @Column(name = "error_mensaje")
    private String errorMensaje;

    @Column(name = "reintentos")
    private Integer reintentos = 0;

    @Column(name = "started_at", nullable = false)
    private Instant startedAt;

    @Column(name = "finished_at")
    private Instant finishedAt;

    @Column(name = "detalle")
    private String detalle; // info adicional: versión OTA, rango temporal, etc.

    @PrePersist
    public void prePersist() {
        if (this.id == null) {
            this.id = UlidCreator.getUlid().toString();
        }
        this.startedAt = Instant.now();
        this.estado = SyncLogEstado.INICIADO;
    }
}
```

### Enums

```java
public enum TipoSync {
    ALERT,        // sincronización de alerta crítica
    HOURLY,       // sincronización de agregado horario
    DAILY,        // sincronización de resumen diario
    OTA,          // actualización de modelo TFLite
    CONNECTIVITY  // cambio de estado online/offline
}

public enum SyncLogEstado {
    INICIADO, COMPLETADO, FALLIDO
}
```

---

## Flujo Canal Tiempo Real (Alertas Críticas)

```
Edge AI publica en Mosquitto:
edge/internal/{tenantId}/{parcelaId}/alert/critical
        ↓
AlertSyncListener.onMessage() (Edge Sync suscrito)
        ↓
¿Edge Sync está online?
├── SÍ →
│   PublishToCloudService.publishAlert(payload)
│   → publica en EMQX: /edge/{tenantId}/alerts/critical
│   → EdgeAlert.syncEstado = SINCRONIZADO
│   → SyncLog guardado (COMPLETADO)
│
└── NO → modo offline
    EdgeAlert ya está en BD con syncEstado=PENDIENTE
    (lo guardó Edge AI antes de publicar el MQTT)
    Se sincronizará al reconectarse (ver flujo recuperación)
```

---

## Flujo Recuperación Offline

```
ConnectivityMonitor detecta reconexión
        ↓
SyncOrchestrator.syncPendientes()
        ↓
1. Lee edge_alerts WHERE syncEstado=PENDIENTE
   → publica en EMQX en orden cronológico
   → marca SINCRONIZADO

2. Lee hourly_aggregates WHERE syncEstado=PENDIENTE
   → publica en EMQX
   → marca SINCRONIZADO

3. Lee daily_summaries WHERE syncEstado=PENDIENTE
   → publica en EMQX
   → marca SINCRONIZADO

SyncLog guardado con tipo CONNECTIVITY y detalle:
"Reconexión tras X minutos offline. Sincronizados: N alertas, M agregados"
```

---

## Flujo Canal Horario

```
@Scheduled cada hora (HourlySyncScheduler):
        ↓
¿online?
├── SÍ →
│   Lee hourly_aggregates WHERE syncEstado=PENDIENTE
│   → publica en EMQX: /edge/{tenantId}/aggregates/hourly
│   → marca SINCRONIZADO
│   → SyncLog guardado (COMPLETADO)
│
└── NO → los agregados quedan PENDIENTE en BD
          se sincronizan al reconectarse
```

---

## Flujo Canal Diario

```
@Scheduled cada día a las 00:05 (DailySyncScheduler):
        ↓
¿online?
├── SÍ →
│   Lee daily_summaries WHERE syncEstado=PENDIENTE
│   → publica en EMQX: /edge/{tenantId}/summary/daily
│   → marca SINCRONIZADO
│   → SyncLog guardado (COMPLETADO)
│
└── NO → resúmenes quedan PENDIENTE en BD
          se sincronizan al reconectarse
```

---

## Flujo OTA (Actualización Modelo TFLite)

```
OtaListener recibe en EMQX /cloud/{tenantId}/model/update:
{
  "modelId": "ulid",
  "version": "v1.1.0",
  "downloadUrl": "http://api-gateway/api/models/{id}/download",
  "checksum": "sha256:abc123..."
}
        ↓
OtaDownloader.download(downloadUrl)
→ descarga archivo .tflite via HTTP
        ↓
¿checksum SHA-256 válido?
├── NO →
│   SyncLog (FALLIDO, detalle: "checksum inválido")
│   Mantiene modelo anterior activo
│   Reintenta en próxima notificación
│
└── SÍ →
    ModelDeployer.deploy(archivo, version)
    → guarda en /models/irrigation-{version}.tflite
    → llama Edge AI: POST /api/edge/ai/model/reload
    → SyncLog (COMPLETADO, detalle: "v_anterior → v1.1.0")
```

---

## Vigilancia de Conectividad

```java
// ConnectivityMonitor — @Scheduled cada 30 segundos
@Scheduled(fixedDelay = 30000)
public void checkConnectivity() {
    boolean ahora = mqttCloudClient.isConnected();

    if (ahora != estadoAnterior) {
        if (ahora) {
            // Reconexión detectada
            syncLogService.logConectividad("ONLINE", duracionOffline);
            syncOrchestrator.syncPendientes(); // sincroniza todo lo acumulado
        } else {
            // Pérdida detectada
            inicioOffline = Instant.now();
            syncLogService.logConectividad("OFFLINE", null);
        }
        estadoAnterior = ahora;
    }
}
```

---

## Repositorios que lee Edge Sync

Edge Sync lee directamente de TimescaleDB local (misma BD `agricloud_edge`)
las tablas escritas por Edge AI. No hace llamadas REST a Edge AI.

```java
// Lee edge_alerts escritas por Edge AI
EdgeAlertRepository.findBySyncEstadoOrderByOccurredAtAsc(SyncEstado.PENDIENTE)

// Lee hourly_aggregates escritas por Edge AI
HourlyAggregateRepository.findBySyncEstadoOrderByHoraAsc(SyncEstado.PENDIENTE)

// Lee daily_summaries escritas por Edge AI
DailySummaryRepository.findBySyncEstadoOrderByFechaAsc(SyncEstado.PENDIENTE)
```

**Nota:** Edge Sync importa las entidades JPA `EdgeAlert`, `HourlyAggregate` y
`DailySummary` definidas en Edge AI. En el monorepo comparten el mismo módulo
de modelos edge o se duplican — para el TFM se duplican por simplicidad,
manteniendo cada servicio autónomo.

---

## Endpoints REST

### GET /api/edge/sync/status
Estado actual de conectividad y sincronización.

**Response 200:**
```json
{
  "cloudConectado": true,
  "ultimaSyncAlert": "2026-06-01T10:00:00Z",
  "ultimaSyncHourly": "2026-06-01T09:00:00Z",
  "ultimaSyncDaily": "2026-06-01T00:05:00Z",
  "pendientesAlert": 0,
  "pendientesHourly": 2,
  "pendientesDaily": 0,
  "modeloActivo": "v1.0.0"
}
```

---

### POST /api/edge/sync/force
Fuerza sincronización inmediata de todos los pendientes.
Útil para debugging o tras recuperación manual.

**Response 200:**
```json
{
  "alertasEnviadas": 0,
  "agregadosEnviados": 2,
  "resumenesEnviados": 0
}
```

---

### GET /api/edge/sync/logs
Historial de sincronizaciones.

**Query params:** `tipo` (opcional), `estado` (opcional), `page`, `size`

**Response 200:** Página de SyncLog

---

## Estructura de Paquetes

```
es.upv.ditmar.agricloud.edge.sync/
├── EdgeSyncApplication.java
├── config/
│   ├── MqttLocalConfig.java            — canal MQTT Mosquitto local (suscripción alertas internas)
│   └── MqttCloudConfig.java            — canal MQTT EMQX cloud (publicación + suscripción OTA)
├── connectivity/
│   └── ConnectivityMonitor.java        — @Scheduled cada 30s, detecta online/offline, dispara sync
├── sync/
│   ├── SyncOrchestrator.java           — coordina syncPendientes() al reconectarse
│   ├── AlertSyncListener.java          — suscrito a Mosquitto interno, reenvía alertas al cloud
│   ├── HourlySyncScheduler.java        — @Scheduled cada hora, lee hourly_aggregates PENDIENTE
│   ├── DailySyncScheduler.java         — @Scheduled 00:05, lee daily_summaries PENDIENTE
│   └── PublishToCloudService.java      — publica mensajes en EMQX cloud via Spring Integration
├── ota/
│   ├── OtaListener.java                — suscrito a EMQX /cloud/{tenantId}/model/update
│   ├── OtaDownloader.java              — descarga .tflite via HTTP + verifica checksum SHA-256
│   └── ModelDeployer.java              — guarda en disco + llama POST /api/edge/ai/model/reload
├── controller/
│   └── EdgeSyncController.java         — endpoints /api/edge/sync/**
├── service/
│   └── SyncLogService.java             — crea y actualiza SyncLog en BD
├── repository/
│   ├── SyncLogRepository.java
│   ├── EdgeAlertRepository.java        — lee edge_alerts PENDIENTE (escritas por Edge AI)
│   ├── HourlyAggregateRepository.java  — lee hourly_aggregates PENDIENTE (escritas por Edge AI)
│   └── DailySummaryRepository.java     — lee daily_summaries PENDIENTE (escritas por Edge AI)
├── model/
│   ├── SyncLog.java
│   ├── TipoSync.java
│   ├── SyncLogEstado.java
│   ├── EdgeAlert.java                  — copia de la entidad de Edge AI (misma tabla BD)
│   ├── HourlyAggregate.java            — copia de la entidad de Edge AI (misma tabla BD)
│   └── DailySummary.java               — copia de la entidad de Edge AI (misma tabla BD)
└── dto/
    ├── SyncStatusResponse.java
    ├── ForceSyncResponse.java
    └── OtaNotification.java            — payload recibido en /cloud/{tenantId}/model/update
```

---

## Reglas de Negocio

1. **Dos conexiones MQTT independientes** — Mosquitto local y EMQX cloud son clientes Paho separados con sus propios `client-id`
2. **Resiliente a desconexiones** — todos los datos a sincronizar tienen `syncEstado=PENDIENTE` en BD; al reconectarse se envían en orden cronológico
3. **Alertas con doble garantía** — MQTT interno para tiempo real + BD para recuperación offline; nunca se pierde una alerta
4. **Verificación OTA obligatoria** — checksum SHA-256 verificado antes de desplegar; fallo = mantiene modelo anterior
5. **No llama REST a Edge AI para datos** — lee directamente de TimescaleDB local (misma BD compartida)
6. **Sí llama REST a Edge AI para OTA** — `POST /api/edge/ai/model/reload` tras desplegar nuevo modelo
7. **SyncLog en cada operación** — toda sincronización exitosa o fallida queda registrada con duración y detalle
8. **ULID** — generado en `@PrePersist`, nunca `@GeneratedValue`

---

## application.yaml

```yaml
server:
  port: 9083

spring:
  application:
    name: edge-sync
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
    local:
      url: ${MQTT_LOCAL_BROKER_URL:tcp://localhost:1883}
      client-id: edge-sync-local-${random.uuid}
      username: ${MQTT_LOCAL_USERNAME:}
      password: ${MQTT_LOCAL_PASSWORD:}
    cloud:
      url: ${MQTT_CLOUD_BROKER_URL:tcp://emqx-cloud:1883}
      client-id: edge-sync-cloud-${random.uuid}
      username: ${MQTT_CLOUD_USERNAME:}
      password: ${MQTT_CLOUD_PASSWORD:}
  topics:
    local:
      alert-input: edge/internal/+/+/alert/critical
    cloud:
      alert-output: /edge/{tenantId}/alerts/critical
      hourly-output: /edge/{tenantId}/aggregates/hourly
      daily-output: /edge/{tenantId}/summary/daily
      ota-update: /cloud/+/model/update
      ota-deploy: /cloud/+/model/deploy

connectivity:
  check-interval-ms: ${CONNECTIVITY_CHECK_MS:30000}

sync:
  retry-attempts: ${SYNC_RETRY_ATTEMPTS:3}
  hourly-cron: "0 0 * * * *"    # cada hora en punto
  daily-cron: "0 5 0 * * *"     # cada día a las 00:05

ota:
  models-path: ${OTA_MODELS_PATH:/models}
  edge-ai-url: ${EDGE_AI_URL:http://localhost:9082}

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
