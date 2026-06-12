# CLAUDE.md — Alert Service

## Descripción

Evalúa umbrales de alertas sobre las lecturas de sensores recibidas via RabbitMQ
y notifica en tiempo real al dashboard Angular via WebSocket.
También almacena el historial de alertas por tenant.

**Puerto:** 8085
**Paquete base:** `es.upv.ditmar.agricloud.alert`
**Base de datos:** PostgreSQL — `agricloud_alert`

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
        <artifactId>spring-boot-starter-amqp</artifactId>
    </dependency>
    <dependency>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-websocket</artifactId>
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
    <dependency>
        <groupId>org.springframework.amqp</groupId>
        <artifactId>spring-rabbit-test</artifactId>
        <scope>test</scope>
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

### Entidad: Alert

```java
@Entity
@Table(name = "alerts")
public class Alert {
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
    @Column(nullable = false)
    private AlertType tipo; // HUMEDAD_BAJA | HUMEDAD_ALTA | TEMPERATURA_ALTA | TEMPERATURA_BAJA | LLUVIA_INTENSA

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Severidad severidad; // INFO | WARNING | CRITICAL

    @Column(nullable = false)
    private String mensaje;

    @Column(name = "valor_medido", nullable = false)
    private Double valorMedido;

    @Column(name = "umbral_superado", nullable = false)
    private Double umbralSuperado;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private EstadoAlerta estado; // ACTIVA | RESUELTA | IGNORADA

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "resolved_at")
    private LocalDateTime resolvedAt;

    @PrePersist
    public void prePersist() {
        if (this.id == null) {
            this.id = UlidCreator.getUlid().toString();
        }
        this.createdAt = LocalDateTime.now();
        this.estado = EstadoAlerta.ACTIVA;
    }
}
```

### Entidad: AlertThreshold

```java
@Entity
@Table(name = "alert_thresholds")
public class AlertThreshold {
    @Id
    @Column(name = "id", updatable = false, nullable = false)
    private String id; // ULID

    @Column(name = "tenant_id", nullable = false)
    private String tenantId;

    @Column(name = "device_id", nullable = false)
    private String deviceId;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_sensor", nullable = false)
    private TipoSensor tipoSensor; // HUMEDAD_SUELO | TEMPERATURA | HUMEDAD_AIRE | LLUVIA

    @Column(name = "valor_minimo")
    private Double valorMinimo;

    @Column(name = "valor_maximo")
    private Double valorMaximo;

    @Column(nullable = false)
    private Boolean activo = true;

    @PrePersist
    public void prePersist() {
        if (this.id == null) {
            this.id = UlidCreator.getUlid().toString();
        }
    }
}
```

### Enums

```java
public enum AlertType {
    HUMEDAD_BAJA, HUMEDAD_ALTA,
    TEMPERATURA_ALTA, TEMPERATURA_BAJA,
    LLUVIA_INTENSA
}

public enum Severidad {
    INFO, WARNING, CRITICAL
}

public enum EstadoAlerta {
    ACTIVA, RESUELTA, IGNORADA
}

public enum TipoSensor {
    HUMEDAD_SUELO, TEMPERATURA, HUMEDAD_AIRE, LLUVIA
}
```

---

## Endpoints REST

### GET /api/alerts
Lista alertas del tenant autenticado con filtros opcionales.

**Headers:** `X-Tenant-ID: {tenantId}`

**Query params:**
- `parcelaId` (opcional)
- `severidad` (opcional) — INFO | WARNING | CRITICAL
- `estado` (opcional) — ACTIVA | RESUELTA | IGNORADA
- `desde` (opcional) — ISO datetime
- `hasta` (opcional) — ISO datetime
- `page` (default 0)
- `size` (default 20)

**Response 200:**
```json
{
  "content": [
    {
      "id": "ulid",
      "fincaId": "ulid",
      "parcelaId": "ulid",
      "deviceId": "ulid",
      "tipo": "HUMEDAD_BAJA",
      "severidad": "CRITICAL",
      "mensaje": "Humedad del suelo por debajo del umbral mínimo",
      "valorMedido": 18.5,
      "umbralSuperado": 25.0,
      "estado": "ACTIVA",
      "createdAt": "2026-06-01T10:00:00"
    }
  ],
  "totalElements": 42,
  "totalPages": 3,
  "page": 0,
  "size": 20
}
```

---

### GET /api/alerts/{id}
Obtiene una alerta por ID.

**Headers:** `X-Tenant-ID: {tenantId}`

**Response 200:** AlertResponse
**Errores:** `404` — alerta no encontrada o no pertenece al tenant

---

### PUT /api/alerts/{id}/resolve
Marca una alerta como resuelta.

**Headers:** `X-Tenant-ID: {tenantId}`

**Response 200:** AlertResponse actualizado con `estado: RESUELTA` y `resolvedAt`

---

### PUT /api/alerts/{id}/ignore
Marca una alerta como ignorada.

**Headers:** `X-Tenant-ID: {tenantId}`

**Response 200:** AlertResponse actualizado con `estado: IGNORADA`

---

### GET /api/alerts/thresholds
Lista los umbrales configurados para el tenant.

**Headers:** `X-Tenant-ID: {tenantId}`

**Response 200:** Lista de AlertThresholdResponse

---

### POST /api/alerts/thresholds
Crea o actualiza un umbral de alerta para un dispositivo.

**Headers:** `X-Tenant-ID: {tenantId}`

**Request Body:**
```json
{
  "deviceId": "ulid",
  "tipoSensor": "HUMEDAD_SUELO",
  "valorMinimo": 25.0,
  "valorMaximo": 80.0
}
```

**Response 201:** AlertThresholdResponse

---

### DELETE /api/alerts/thresholds/{id}
Elimina un umbral de alerta.

**Headers:** `X-Tenant-ID: {tenantId}`

**Response 204**

---

## DTOs

```
dto/
├── AlertResponse.java              — id, fincaId, parcelaId, deviceId, tipo, severidad,
│                                     mensaje, valorMedido, umbralSuperado, estado, createdAt, resolvedAt
├── AlertThresholdRequest.java      — deviceId, tipoSensor, valorMinimo, valorMaximo
├── AlertThresholdResponse.java     — id, deviceId, tipoSensor, valorMinimo, valorMaximo, activo
├── AlertPageResponse.java          — content, totalElements, totalPages, page, size
└── AlertNotification.java          — DTO para WebSocket — id, parcelaId, tipo, severidad, mensaje, createdAt
```

---

## Estructura de Paquetes

```
es.upv.ditmar.agricloud.alert/
├── AlertServiceApplication.java
├── config/
│   ├── RabbitMQConfig.java         — declara exchanges, queues y bindings
│   └── WebSocketConfig.java        — configura STOMP sobre WebSocket
├── controller/
│   ├── AlertController.java        — endpoints /api/alerts/**
│   └── AlertThresholdController.java — endpoints /api/alerts/thresholds/**
├── messaging/
│   └── AlertMessageListener.java   — escucha RabbitMQ: telemetry.exchange → alert.queue
├── websocket/
│   └── AlertWebSocketPublisher.java — publica AlertNotification via STOMP a /topic/alerts/{tenantId}
├── service/
│   ├── AlertService.java           — lógica de negocio de alertas
│   ├── ThresholdEvaluator.java     — evalúa si un valor supera un umbral y determina severidad
│   └── AlertThresholdService.java  — CRUD de umbrales por tenant
├── repository/
│   ├── AlertRepository.java        — findByTenantId con filtros y paginación
│   └── AlertThresholdRepository.java — findByTenantIdAndDeviceId
├── model/
│   ├── Alert.java
│   ├── AlertThreshold.java
│   ├── AlertType.java
│   ├── Severidad.java
│   ├── EstadoAlerta.java
│   └── TipoSensor.java
└── dto/
    ├── AlertResponse.java
    ├── AlertThresholdRequest.java
    ├── AlertThresholdResponse.java
    ├── AlertPageResponse.java
    └── AlertNotification.java
```

---

## Flujo de Procesamiento de Alertas

```
RabbitMQ (telemetry.exchange → alert.queue)
        ↓
AlertMessageListener.onMessage()
        ↓
ThresholdEvaluator.evaluate(lectura, umbrales del device)
        ↓
¿Supera umbral? → SÍ
        ↓
AlertService.createAlert()  →  guarda en PostgreSQL
        ↓
AlertWebSocketPublisher.publish()  →  /topic/alerts/{tenantId}
        ↓
Angular dashboard recibe notificación en tiempo real
```

---

## Configuración RabbitMQ

```java
// RabbitMQConfig.java
@Bean
public TopicExchange telemetryExchange() {
    return new TopicExchange("telemetry.exchange", true, false);
}

@Bean
public Queue alertQueue() {
    return QueueBuilder.durable("alert.queue").build();
}

@Bean
public Binding alertBinding() {
    return BindingBuilder
        .bind(alertQueue())
        .to(telemetryExchange())
        .with("sensor.#");
}
```

---

## Configuración WebSocket

```java
// WebSocketConfig.java
@Configuration
@EnableWebSocketMessageBroker
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {

    @Override
    public void configureMessageBroker(MessageBrokerRegistry registry) {
        registry.enableSimpleBroker("/topic");
        registry.setApplicationDestinationPrefixes("/app");
    }

    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry) {
        registry.addEndpoint("/ws")
                .setAllowedOrigins("${websocket.allowed-origins}")
                .withSockJS();
    }
}
```

El frontend Angular se suscribe a:
```
/topic/alerts/{tenantId}
```

---

## Reglas de Negocio

1. **Multi-tenant** — todas las queries filtran por `tenant_id` del header `X-Tenant-ID`
2. **Evaluación de umbrales** — si no hay umbral configurado para un dispositivo, no se genera alerta
3. **Severidad** se determina por cuánto supera el umbral:
   - `INFO` — supera entre 0-10%
   - `WARNING` — supera entre 10-25%
   - `CRITICAL` — supera más del 25%
4. **No duplicar alertas** — si ya existe una alerta `ACTIVA` del mismo tipo para el mismo dispositivo, no crear otra
5. **WebSocket por tenant** — cada agricultor solo recibe sus propias alertas
6. **ULID** — todos los IDs generados con `UlidCreator.getUlid().toString()` via `@PrePersist`

---

## application.yaml

```yaml
server:
  port: 8085

spring:
  application:
    name: alert-service
  datasource:
    url: jdbc:postgresql://${DB_HOST:localhost}:${DB_PORT:5432}/${DB_NAME:agricloud_alert}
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
  rabbitmq:
    host: ${RABBITMQ_HOST:localhost}
    port: ${RABBITMQ_PORT:5672}
    username: ${RABBITMQ_USER:agri_rabbit_user}
    password: ${RABBITMQ_PASSWORD:changeme}
    virtual-host: /
  websocket:
    allowed-origins: ${WS_ALLOWED_ORIGINS:http://localhost:4200}

rabbitmq:
  exchange: telemetry.exchange
  queues:
    alert: alert.queue
  routing-keys:
    sensor: sensor.#

tenant:
  header: X-Tenant-ID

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
    org.springframework.amqp: INFO
    org.springframework.websocket: INFO
```
