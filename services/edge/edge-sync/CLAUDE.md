# CLAUDE.md — Edge Sync Service

## Descripción

Puente entre la capa edge y la capa cloud.
Monitoriza la conectividad y sincroniza datos de forma selectiva:
alertas críticas en tiempo real, agregados horarios cada hora y
resúmenes diarios una vez al día. También recibe notificaciones OTA
de nuevos modelos TFLite y los descarga del cloud.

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
    <!-- MQTT para sincronización con EMQX cloud y recepción OTA -->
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
    private TipoSync tipoSync; // ALERT | HOURLY | DAILY | OTA

    @Enumerated(EnumType.STRING)
    @Column(name = "estado", nullable = false)
    private SyncLogEstado estado; // INICIADO | COMPLETADO | FALLIDO

    @Column(name = "registros_enviados")
    private Integer registrosEnviados;

    @Column(name = "error_mensaje")
    private String errorMensaje;

    @Column(name = "started_at", nullable = false)
    private LocalDateTime startedAt;

    @Column(name = "finished_at")
    private LocalDateTime finishedAt;

    @PrePersist
    public void prePersist() {
        if (this.id == null) {
            this.id = UlidCreator.getUlid().toString();
        }
        this.startedAt = LocalDateTime.now();
        this.estado = SyncLogEstado.INICIADO;
    }
}
```

### Enums

```java
public enum TipoSync { ALERT, HOURLY, DAILY, OTA }
public enum SyncLogEstado { INICIADO, COMPLETADO, FALLIDO }
```

---

## Estructura de Paquetes

```
es.upv.ditmar.agricloud.edge.sync/
├── EdgeSyncApplication.java
├── config/
│   ├── MqttLocalConfig.java        — canal MQTT Mosquitto local (publicar alertas)
│   └── MqttCloudConfig.java        — canal MQTT EMQX cloud (suscribirse a OTA)
├── connectivity/
│   └── ConnectivityMonitor.java    — hilo que verifica conectividad con EMQX cloud cada 30s
├── sync/
│   ├── AlertSyncChannel.java       — envía alertas críticas a /edge/{tenantId}/alerts/critical
│   ├── HourlySyncChannel.java      — envía agregados horarios a /edge/{tenantId}/aggregates/hourly
│   └── DailySyncChannel.java       — envía resúmenes diarios a /edge/{tenantId}/summary/daily
├── ota/
│   ├── OtaListener.java            — escucha /cloud/{tenantId}/model/update en EMQX cloud
│   ├── OtaDownloader.java          — descarga el modelo .tflite via HTTP del ai-model-service
│   └── ModelDeployer.java          — guarda el modelo en disco y notifica a edge-ai para recargarlo
├── scheduler/
│   ├── HourlySyncScheduler.java    — @Scheduled cada hora
│   └── DailySyncScheduler.java     — @Scheduled cada día a las 00:05
├── controller/
│   └── EdgeSyncController.java     — endpoints /api/edge/sync/**
├── service/
│   └── SyncOrchestrator.java       — coordina el proceso de sincronización completo
├── repository/
│   └── SyncLogRepository.java
├── model/
│   ├── SyncLog.java
│   ├── TipoSync.java
│   └── SyncLogEstado.java
└── dto/
    ├── SyncStatusResponse.java     — estado actual de conectividad y última sincronización
    └── OtaNotification.java        — payload recibido en /cloud/{tenantId}/model/update
```

---

## Tópicos MQTT

### Publica en Mosquitto local → EMQX cloud:
```
/edge/{tenantId}/alerts/critical      ← alertas en tiempo real
/edge/{tenantId}/aggregates/hourly    ← cada hora
/edge/{tenantId}/summary/daily        ← cada día
```

### Suscrito en EMQX cloud:
```
/cloud/{tenantId}/model/update        ← notificación OTA nuevo modelo
/cloud/{tenantId}/model/deploy        ← despliegue forzado
```

---

## Endpoints REST

### GET /api/edge/sync/status
Estado actual de conectividad y sincronización.

**Response 200:**
```json
{
  "cloudConectado": true,
  "ultimaSyncAlert": "2026-06-01T10:00:00",
  "ultimaSyncHourly": "2026-06-01T09:00:00",
  "ultimaSyncDaily": "2026-06-01T00:05:00",
  "pendientesAlert": 0,
  "pendientesHourly": 2,
  "pendientesDaily": 0,
  "modeloActivo": "v1.0.0"
}
```

---

### POST /api/edge/sync/force
Fuerza una sincronización inmediata de todos los tipos pendientes.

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

## Flujo de Sincronización

```
ConnectivityMonitor (cada 30s)
├── ¿EMQX cloud accesible? → NO → modo offline, acumular en BD
└── SÍ → modo online

AlertSyncChannel (tiempo real, cuando hay alertas críticas nuevas)
    ↓
Consulta edge-ingestion: GET /api/edge/readings/pending (tipo ALERT)
    ↓
Publica en EMQX: /edge/{tenantId}/alerts/critical
    ↓
Marca como SINCRONIZADO en edge-ingestion

HourlySyncScheduler (@Scheduled cada hora)
    ↓
Consulta edge-ai: GET /api/edge/ai/aggregates/hourly (pendientes)
    ↓
Publica en EMQX: /edge/{tenantId}/aggregates/hourly
    ↓
Marca como SINCRONIZADO

DailySyncScheduler (@Scheduled cada día 00:05)
    ↓
Consulta edge-ai: GET /api/edge/ai/summaries/daily (pendientes)
    ↓
Publica en EMQX: /edge/{tenantId}/summary/daily
    ↓
Marca como SINCRONIZADO
```

---

## Flujo OTA

```
OtaListener recibe en /cloud/{tenantId}/model/update:
{
  "modelId": "ulid",
  "version": "v1.1.0",
  "downloadUrl": "http://api-gateway/api/models/{id}/download",
  "checksum": "sha256:abc123..."
}
        ↓
OtaDownloader.download(downloadUrl)
        ↓
Verificar checksum SHA-256
        ↓
ModelDeployer.deploy(archivo, version)
├── Guarda en /models/irrigation-{version}.tflite
└── Llama a edge-ai: POST /api/edge/ai/model/reload
        ↓
Nuevo modelo activo en edge-ai
```

---

## Reglas de Negocio

1. **Resiliente a desconexiones** — acumula datos en BD cuando no hay conexión, sincroniza cuando se recupera
2. **Dos conexiones MQTT** — una a Mosquitto local y otra a EMQX cloud, independientes
3. **Verificación de checksum** — el modelo OTA se verifica con SHA-256 antes de desplegarse
4. **Sincronización selectiva** — alertas en tiempo real, agregados horarios, resúmenes diarios
5. **ULID** — todos los IDs generados con `UlidCreator.getUlid().toString()` via `@PrePersist`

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
      url: ${MQTT_CLOUD_BROKER_URL:tcp://localhost:1884}
      client-id: edge-sync-cloud-${random.uuid}
      username: ${MQTT_CLOUD_USERNAME:}
      password: ${MQTT_CLOUD_PASSWORD:}
  topics:
    alerts: /edge/{tenantId}/alerts/critical
    aggregates: /edge/{tenantId}/aggregates/hourly
    summary: /edge/{tenantId}/summary/daily
    ota-update: /cloud/{tenantId}/model/update
    ota-deploy: /cloud/{tenantId}/model/deploy

sync:
  interval-seconds: ${SYNC_INTERVAL_SECONDS:3600}
  retry-attempts: ${SYNC_RETRY_ATTEMPTS:3}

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
