# CLAUDE.md — AI Model Service

## Descripción

Gestiona el ciclo de vida de los modelos TFLite de decisión de riego.
Permite subir nuevas versiones, activar una versión concreta y distribuirla
a los dispositivos edge via MQTT (OTA — Over The Air).

**Puerto:** 8086
**Paquete base:** `es.upv.ditmar.agricloud.aimodel`
**Base de datos:** PostgreSQL — `agricloud_aimodel`
**Almacenamiento de modelos:** sistema de archivos local en `/app/models`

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
    <!-- MQTT para distribución OTA al edge -->
    <dependency>
        <groupId>org.springframework.integration</groupId>
        <artifactId>spring-integration-mqtt</artifactId>
    </dependency>
    <dependency>
        <groupId>org.eclipse.paho</groupId>
        <artifactId>org.eclipse.paho.client.mqttv3</artifactId>
        <version>1.2.5</version>
    </dependency>
    <!-- ULID — IDs ordenables por tiempo, mejor rendimiento de indexación que UUID -->
    <dependency>
        <groupId>com.github.f4b6a3</groupId>
        <artifactId>ulid-creator</artifactId>
        <version>5.2.3</version>
    </dependency>
</dependencies>
```

---

## Modelo de Datos

### Entidad: AiModel

```java
@Entity
@Table(name = "ai_models")
public class AiModel {
    @Id
    @Column(name = "id", updatable = false, nullable = false)
    private String id; // ULID

    @Column(name = "tenant_id", nullable = false)
    private String tenantId;

    @Column(nullable = false)
    private String version; // e.g. "v1.0.0", "v1.1.0"

    @Column(nullable = false)
    private String nombre; // nombre descriptivo del modelo

    @Column
    private String descripcion;

    @Column(name = "file_path", nullable = false)
    private String filePath; // ruta en el sistema de archivos: /app/models/{tenantId}/{version}.tflite

    @Column(name = "file_size")
    private Long fileSize; // bytes

    @Column(name = "checksum", nullable = false)
    private String checksum; // SHA-256 del archivo — para verificar integridad en el edge

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ModelEstado estado; // SUBIDO | ACTIVO | DEPRECADO

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "activated_at")
    private LocalDateTime activatedAt;

    @PrePersist
    public void prePersist() {
        if (this.id == null) {
            this.id = UlidCreator.getUlid().toString();
        }
        this.createdAt = LocalDateTime.now();
        this.estado = ModelEstado.SUBIDO;
    }
}
```

### Enum: ModelEstado

```java
public enum ModelEstado {
    SUBIDO,      // recién subido, no activo
    ACTIVO,      // versión activa — la que se distribuye al edge
    DEPRECADO    // versión antigua — ya no se distribuye
}
```

---

## Endpoints REST

### POST /api/models/upload
Sube un nuevo modelo TFLite.

**Headers:** `X-Tenant-ID: {tenantId}`, `Content-Type: multipart/form-data`

**Request (multipart):**
- `file` — archivo `.tflite`
- `version` — string (e.g. "v1.1.0")
- `nombre` — nombre descriptivo
- `descripcion` — descripción opcional

**Response 201:**
```json
{
  "id": "ulid",
  "tenantId": "ulid",
  "version": "v1.1.0",
  "nombre": "Modelo riego mediterráneo",
  "descripcion": "Optimizado para cultivos de secano",
  "fileSize": 245760,
  "checksum": "sha256:abc123...",
  "estado": "SUBIDO",
  "createdAt": "2026-06-01T10:00:00"
}
```

**Errores:**
- `400` — archivo no es .tflite o versión ya existe
- `413` — archivo demasiado grande (>50MB)

---

### GET /api/models
Lista todos los modelos del tenant.

**Headers:** `X-Tenant-ID: {tenantId}`

**Response 200:** Lista de AiModelResponse

---

### GET /api/models/{id}
Obtiene un modelo por ID.

**Headers:** `X-Tenant-ID: {tenantId}`

**Response 200:** AiModelResponse
**Errores:** `404` — modelo no encontrado

---

### GET /api/models/active
Obtiene el modelo activo actual del tenant.

**Headers:** `X-Tenant-ID: {tenantId}`

**Response 200:** AiModelResponse
**Errores:** `404` — no hay modelo activo

---

### POST /api/models/{id}/activate
Activa un modelo y lo distribuye a todos los edges del tenant via MQTT OTA.

**Headers:** `X-Tenant-ID: {tenantId}`

**Response 200:**
```json
{
  "id": "ulid",
  "version": "v1.1.0",
  "estado": "ACTIVO",
  "activatedAt": "2026-06-01T10:00:00",
  "otaNotified": true
}
```

**Lógica:**
1. Marca el modelo anterior como `DEPRECADO`
2. Marca el nuevo modelo como `ACTIVO`
3. Publica notificación MQTT OTA a `/cloud/{tenantId}/model/update`

---

### GET /api/models/{id}/download
Descarga el archivo `.tflite` del modelo.

**Headers:** `X-Tenant-ID: {tenantId}`

**Response 200:** archivo binario `.tflite`
**Content-Type:** `application/octet-stream`

---

### DELETE /api/models/{id}
Elimina un modelo. Solo se puede eliminar modelos en estado `SUBIDO` o `DEPRECADO`.

**Headers:** `X-Tenant-ID: {tenantId}`

**Response 204**
**Errores:** `409` — no se puede eliminar un modelo `ACTIVO`

---

## DTOs

```
dto/
├── AiModelResponse.java        — id, tenantId, version, nombre, descripcion,
│                                 fileSize, checksum, estado, createdAt, activatedAt
├── AiModelUploadRequest.java   — version, nombre, descripcion (el file va como MultipartFile)
└── ActivateModelResponse.java  — id, version, estado, activatedAt, otaNotified
```

---

## Estructura de Paquetes

```
es.upv.ditmar.agricloud.aimodel/
├── AiModelServiceApplication.java
├── config/
│   └── MqttConfig.java             — configura canal de salida MQTT para OTA
├── controller/
│   └── AiModelController.java      — endpoints /api/models/**
├── service/
│   ├── AiModelService.java         — lógica de negocio: upload, activate, list
│   ├── ModelStorageService.java    — gestión de archivos en sistema de ficheros
│   └── OtaDistributionService.java — publica notificación MQTT al edge
├── mqtt/
│   └── OtaMqttPublisher.java       — publica en /cloud/{tenantId}/model/update
├── repository/
│   └── AiModelRepository.java      — findByTenantId, findByTenantIdAndEstado
├── model/
│   ├── AiModel.java
│   └── ModelEstado.java
└── dto/
    ├── AiModelResponse.java
    ├── AiModelUploadRequest.java
    └── ActivateModelResponse.java
```

---

## Flujo OTA

```
POST /api/models/{id}/activate
        ↓
AiModelService.activate()
├── depreca modelo anterior
├── activa nuevo modelo
└── llama OtaDistributionService.notify()
        ↓
OtaMqttPublisher.publish()
        ↓
EMQX → tópico: /cloud/{tenantId}/model/update
        ↓
Payload:
{
  "modelId": "ulid",
  "version": "v1.1.0",
  "downloadUrl": "http://api-gateway/api/models/{id}/download",
  "checksum": "sha256:abc123...",
  "timestamp": "2026-06-01T10:00:00"
}
        ↓
Edge Sync Service recibe la notificación
└── descarga el modelo via downloadUrl
└── verifica checksum
└── despliega en Edge AI Service
```

---

## Reglas de Negocio

1. **Multi-tenant** — cada tenant gestiona sus propios modelos independientemente
2. **Solo un modelo ACTIVO** por tenant — al activar uno, el anterior pasa a DEPRECADO
3. **Checksum SHA-256** — se calcula al subir y se incluye en la notificación OTA para verificar integridad
4. **Versión única** — no puede haber dos modelos con la misma versión para el mismo tenant
5. **No eliminar ACTIVO** — solo se pueden eliminar modelos en estado SUBIDO o DEPRECADO
6. **Almacenamiento** — los archivos se guardan en `{MODELS_STORAGE_PATH}/{tenantId}/{version}.tflite`
7. **ULID** — todos los IDs generados con `UlidCreator.getUlid().toString()` via `@PrePersist`

---

## application.yaml

```yaml
server:
  port: 8086

spring:
  application:
    name: ai-model-service
  datasource:
    url: jdbc:postgresql://${DB_HOST:localhost}:${DB_PORT:5432}/${DB_NAME:agricloud_aimodel}
    username: ${DB_USER:agriuser}
    password: ${DB_PASSWORD:changeme}
    driver-class-name: org.postgresql.Driver
  jpa:
    hibernate:
      ddl-auto: update
    show-sql: false
    properties:
      hibernate:
        dialect: org.hibernate.dialect.PostgreSQLDialect
        format_sql: true
  servlet:
    multipart:
      enabled: true
      max-file-size: ${MAX_FILE_SIZE:50MB}
      max-request-size: ${MAX_REQUEST_SIZE:50MB}

mqtt:
  broker:
    url: ${MQTT_BROKER_URL:tcp://localhost:1883}
    client-id: ai-model-service-${random.uuid}
    username: ${MQTT_USERNAME:}
    password: ${MQTT_PASSWORD:}
  topics:
    model-update: cloud/{tenantId}/model/update
    model-deploy: cloud/{tenantId}/model/deploy

tenant:
  header: X-Tenant-ID

models:
  storage:
    path: ${MODELS_STORAGE_PATH:/app/models}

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
