# CLAUDE.md — Telemetry Service

## Descripción

Gestiona la ingesta y consulta de lecturas de sensores IoT.
Es el único microservicio del proyecto con **arquitectura hexagonal + CQRS lite**.

- **Command side** — entrada exclusiva por MQTT (Edge Sync → EMQX → Telemetry Service)
- **Query side** — entrada exclusiva por HTTP REST (frontend Angular)

**No evalúa umbrales ni genera alertas** — publica eventos a RabbitMQ y Alert Service los consume.

**Puerto:** 8084
**Paquete base:** `es.upv.ditmar.agricloud.telemetry`
**Base de datos:** TimescaleDB (PostgreSQL 16) — `agricloud_telemetry`

---

## Justificación Arquitectónica (para la memoria TFM)

Se aplica arquitectura hexagonal + CQRS lite porque:
1. **Dos adaptadores de entrada heterogéneos** — MQTT (ingesta) y HTTP REST (consulta frontend) con responsabilidades completamente distintas
2. **Separación natural command/query** — la escritura nunca viene por HTTP y la lectura nunca viene por MQTT
3. **Aislamiento del dominio** — `LecturaSensor` como value object inmutable, independiente de JPA y de Spring Integration
4. **Testabilidad** — los handlers de aplicación son POJOS sin dependencias de infraestructura

---

## Dependencias Maven (pom.xml completo)

```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0" xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
    xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 https://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>
    <parent>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-parent</artifactId>
        <version>3.5.14</version>
        <relativePath/>
    </parent>
    <groupId>es.upv.ditmar</groupId>
    <artifactId>telemetry-service</artifactId>
    <version>0.0.1-SNAPSHOT</version>
    <name>telemetry-service</name>
    <description>Telemetry Service — AgriCloud Platform</description>

    <properties>
        <java.version>21</java.version>
    </properties>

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
        <!-- RabbitMQ — publicación de integration events hacia Alert Service -->
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-amqp</artifactId>
        </dependency>
        <dependency>
            <groupId>org.springframework.amqp</groupId>
            <artifactId>spring-rabbit-test</artifactId>
            <scope>test</scope>
        </dependency>
        <!-- MQTT — suscripción a EMQX cloud para recibir datos del edge -->
        <dependency>
            <groupId>org.springframework.integration</groupId>
            <artifactId>spring-integration-mqtt</artifactId>
        </dependency>
        <dependency>
            <groupId>org.eclipse.paho</groupId>
            <artifactId>org.eclipse.paho.client.mqttv3</artifactId>
            <version>1.2.5</version>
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
        <!-- ULID — IDs ordenables por tiempo -->
        <dependency>
            <groupId>com.github.f4b6a3</groupId>
            <artifactId>ulid-creator</artifactId>
            <version>5.2.3</version>
        </dependency>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-test</artifactId>
            <scope>test</scope>
        </dependency>
    </dependencies>

    <build>
        <plugins>
            <plugin>
                <groupId>org.springframework.boot</groupId>
                <artifactId>spring-boot-maven-plugin</artifactId>
                <configuration>
                    <excludes>
                        <exclude>
                            <groupId>org.projectlombok</groupId>
                            <artifactId>lombok</artifactId>
                        </exclude>
                    </excludes>
                </configuration>
            </plugin>
            <plugin>
                <groupId>org.apache.maven.plugins</groupId>
                <artifactId>maven-compiler-plugin</artifactId>
                <executions>
                    <execution>
                        <id>default-compile</id>
                        <phase>compile</phase>
                        <goals><goal>compile</goal></goals>
                        <configuration>
                            <annotationProcessorPaths>
                                <path>
                                    <groupId>org.projectlombok</groupId>
                                    <artifactId>lombok</artifactId>
                                </path>
                            </annotationProcessorPaths>
                        </configuration>
                    </execution>
                    <execution>
                        <id>default-testCompile</id>
                        <phase>test-compile</phase>
                        <goals><goal>testCompile</goal></goals>
                        <configuration>
                            <annotationProcessorPaths>
                                <path>
                                    <groupId>org.projectlombok</groupId>
                                    <artifactId>lombok</artifactId>
                                </path>
                            </annotationProcessorPaths>
                        </configuration>
                    </execution>
                </executions>
            </plugin>
        </plugins>
    </build>
</project>
```

---

## Configuración application.yaml

```yaml
server:
  port: 8084

spring:
  application:
    name: telemetry-service
  datasource:
    url: jdbc:postgresql://${DB_HOST:localhost}:${DB_PORT:5433}/${DB_NAME:agricloud_telemetry}
    username: ${DB_USER:agri_ts_user}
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
    username: ${RABBITMQ_USER:guest}
    password: ${RABBITMQ_PASSWORD:guest}
    virtual-host: /

mqtt:
  broker:
    url: ${MQTT_BROKER_URL:tcp://localhost:1883}
    client-id: telemetry-service-${random.uuid}
    username: ${MQTT_USERNAME:}
    password: ${MQTT_PASSWORD:}
  topics:
    alerts: /edge/+/alerts/critical
    hourly: /edge/+/aggregates/hourly
    daily:  /edge/+/summary/daily

rabbitmq:
  exchange: telemetry.exchange
  routing-key:
    alert:  telemetry.alert
    hourly: telemetry.hourly
    daily:  telemetry.daily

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
    org.springframework.integration.mqtt: INFO
```

**Nota:** Los tópicos MQTT están alineados con los definidos en el `CLAUDE.md` global:
`/edge/{tenantId}/alerts/critical`, `/edge/{tenantId}/aggregates/hourly`, `/edge/{tenantId}/summary/daily`.
El `+` es el wildcard MQTT que captura el `tenantId`.

---

## Arquitectura Hexagonal — Estructura de Paquetes

```
es.upv.ditmar.agricloud.telemetry/
│
├── domain/
│   ├── model/
│   │   ├── LecturaSensor.java              ← Value Object inmutable (no entidad JPA)
│   │   ├── TipoLectura.java                ← enum
│   │   └── TipoAgregado.java               ← enum ALERT | HOURLY | DAILY
│   ├── port/
│   │   ├── LecturaRepository.java          ← puerto de salida (interfaz)
│   │   └── TelemetryEventPublisher.java    ← puerto de salida hacia RabbitMQ (interfaz)
│   └── event/
│       ├── LecturaRecibidaEvent.java       ← Domain Event (ApplicationEventPublisher interno)
│       └── TelemetryIntegrationEvent.java  ← Integration Event (sale a RabbitMQ)
│
├── application/
│   ├── command/
│   │   └── ingest/
│   │       ├── IngestLecturaCommand.java
│   │       └── IngestLecturaCommandHandler.java
│   ├── query/
│   │   ├── ultimovalor/
│   │   │   ├── GetUltimoValorQuery.java
│   │   │   └── GetUltimoValorQueryHandler.java
│   │   ├── historico/
│   │   │   ├── GetHistoricoQuery.java
│   │   │   └── GetHistoricoQueryHandler.java
│   │   └── resumen/
│   │       ├── GetResumenParcelaQuery.java
│   │       └── GetResumenParcelaQueryHandler.java
│   └── dto/
│       ├── LecturaDto.java
│       ├── UltimoValorDto.java
│       ├── HistoricoDto.java
│       └── ResumenParcelaDto.java
│
├── infrastructure/
│   ├── persistence/
│   │   ├── TimescaleLecturaRepository.java ← implementa domain/port/LecturaRepository
│   │   ├── LecturaEntity.java              ← entidad JPA para TimescaleDB
│   │   └── LecturaMapper.java              ← LecturaEntity ↔ LecturaSensor
│   ├── messaging/
│   │   ├── inbound/
│   │   │   ├── MqttMessageListener.java    ← adaptador entrada MQTT → IngestLecturaCommand
│   │   │   └── MqttPayloadParser.java      ← parsea JSON del tópico + extrae tenantId
│   │   └── outbound/
│   │       ├── RabbitMQTelemetryPublisher.java        ← implementa TelemetryEventPublisher
│   │       └── TelemetryIntegrationEventMapper.java   ← LecturaRecibidaEvent → IntegrationEvent
│   └── config/
│       ├── MqttConfig.java                 ← Spring Integration MQTT beans
│       ├── RabbitMQConfig.java             ← exchange, queues, bindings
│       └── JpaConfig.java
│
└── api/
    ├── controller/
    │   └── TelemetryQueryController.java   ← adaptador HTTP entrada (solo GET, query side)
    ├── dto/
    │   ├── request/
    │   │   └── HistoricoRequest.java       ← parámetros de consulta con @Valid
    │   └── response/
    │       ├── LecturaResponse.java
    │       ├── UltimoValorResponse.java
    │       ├── HistoricoResponse.java
    │       └── ResumenParcelaResponse.java
    ├── mapper/
    │   └── TelemetryApiMapper.java         ← Dto → Response (sin lógica de negocio)
    └── config/
        └── TenantConfig.java               ← interceptor X-Tenant-ID → TenantContext
```

---

## Modelo de Dominio

### LecturaSensor (Value Object)

```java
// Value Object inmutable — sin anotaciones JPA, sin Lombok @Data (usar @Value o constructor manual)
public final class LecturaSensor {
    private final String id;          // ULID
    private final String tenantId;
    private final String deviceId;
    private final String parcelaId;
    private final String fincaId;
    private final TipoLectura tipo;   // HUMEDAD_SUELO | TEMPERATURA | HUMEDAD_AIRE | LLUVIA
    private final TipoAgregado agregado; // ALERT | HOURLY | DAILY
    private final Double valor;
    private final String unidad;      // ej: "%" | "°C" | "mm"
    private final Instant timestamp;  // momento de la lectura en campo
    private final Instant receivedAt; // momento de recepción en cloud
}
```

### TipoLectura

```java
public enum TipoLectura {
    HUMEDAD_SUELO,
    TEMPERATURA,
    HUMEDAD_AIRE,
    LLUVIA
}
```

### TipoAgregado

```java
public enum TipoAgregado {
    ALERT,   // lectura crítica inmediata del edge
    HOURLY,  // agregado horario del edge
    DAILY    // resumen diario del edge
}
```

### Eventos de Dominio

```java
// Domain Event — se publica internamente con ApplicationEventPublisher
// Alert Service NO lo consume — es solo para desacoplar el handler del publisher
public class LecturaRecibidaEvent {
    private final LecturaSensor lectura;
    private final Instant occurredAt;
}

// Integration Event — sale a RabbitMQ, Alert Service lo consume
public class TelemetryIntegrationEvent {
    private String tenantId;
    private String deviceId;
    private String parcelaId;
    private String fincaId;
    private String tipo;        // TipoLectura como String para serialización JSON
    private String agregado;    // TipoAgregado como String
    private Double valor;
    private String unidad;
    private Instant timestamp;
}
```

---

## Capa de Aplicación

### IngestLecturaCommand

```java
public class IngestLecturaCommand {
    private final String tenantId;    // extraído del tópico MQTT (/edge/{tenantId}/...)
    private final String deviceId;
    private final String parcelaId;
    private final String fincaId;
    private final TipoLectura tipo;
    private final TipoAgregado agregado;
    private final Double valor;
    private final String unidad;
    private final Instant timestamp;
}
```

### IngestLecturaCommandHandler

```java
@Component
@RequiredArgsConstructor
public class IngestLecturaCommandHandler {

    private final LecturaRepository lecturaRepository;           // puerto — no la impl
    private final ApplicationEventPublisher eventPublisher;

    @Transactional
    public void handle(IngestLecturaCommand command) {
        LecturaSensor lectura = LecturaSensor.from(command);     // factory method en domain
        lecturaRepository.save(lectura);
        eventPublisher.publishEvent(new LecturaRecibidaEvent(lectura, Instant.now()));
    }
}
```

### GetUltimoValorQuery / Handler

```java
public class GetUltimoValorQuery {
    private final String tenantId;
    private final String deviceId;
    private final TipoLectura tipo; // opcional — null = último valor de cualquier tipo
}

@Component
@RequiredArgsConstructor
public class GetUltimoValorQueryHandler {
    private final LecturaRepository lecturaRepository;

    public UltimoValorDto handle(GetUltimoValorQuery query) {
        return lecturaRepository.findUltimoValor(query.getTenantId(), query.getDeviceId(), query.getTipo());
    }
}
```

### GetHistoricoQuery / Handler

```java
public class GetHistoricoQuery {
    private final String tenantId;
    private final String deviceId;
    private final TipoLectura tipo;
    private final Instant desde;
    private final Instant hasta;
    private final int limite; // máximo 1000 registros
}
```

### GetResumenParcelaQuery / Handler

```java
// Devuelve el último valor conocido de cada sensor en la parcela
// Usado por el frontend para colorear el semáforo de la parcela en el mapa
public class GetResumenParcelaQuery {
    private final String tenantId;
    private final String parcelaId;
}
```

---

## Capa de Infraestructura

### LecturaEntity (JPA — TimescaleDB)

```java
@Entity
@Table(name = "lecturas_sensor")
public class LecturaEntity {
    @Id
    @Column(name = "id", updatable = false, nullable = false)
    private String id; // ULID

    @Column(name = "tenant_id", nullable = false)
    private String tenantId;

    @Column(name = "device_id", nullable = false)
    private String deviceId;

    @Column(name = "parcela_id", nullable = false)
    private String parcelaId;

    @Column(name = "finca_id", nullable = false)
    private String fincaId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TipoLectura tipo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TipoAgregado agregado;

    @Column(nullable = false)
    private Double valor;

    @Column
    private String unidad;

    @Column(nullable = false)
    private Instant timestamp;  // tiempo hypertable key — TimescaleDB lo usa para particionado

    @Column(name = "received_at", nullable = false)
    private Instant receivedAt;
}
```

**Nota TimescaleDB:** La columna `timestamp` es la clave de particionado del hypertable.
Crear la hypertable manualmente tras el primer arranque:
```sql
SELECT create_hypertable('lecturas_sensor', 'timestamp');
```
Con `ddl-auto: update` Hibernate crea la tabla normal; el hypertable se convierte con ese comando una sola vez.

### MqttMessageListener

```java
@Component
@RequiredArgsConstructor
public class MqttMessageListener {

    private final IngestLecturaCommandHandler commandHandler;
    private final MqttPayloadParser payloadParser;

    // Llamado por Spring Integration cuando llega un mensaje MQTT
    @ServiceActivator(inputChannel = "mqttInputChannel")
    public void handleMessage(Message<String> message) {
        String topic = message.getHeaders().get(MqttHeaders.RECEIVED_TOPIC, String.class);
        String payload = message.getPayload();

        IngestLecturaCommand command = payloadParser.parse(topic, payload);
        commandHandler.handle(command);
    }
}
```

### MqttPayloadParser

Extrae el `tenantId` del tópico y parsea el payload JSON:

```java
// Tópico: /edge/{tenantId}/alerts/critical
// Tópico: /edge/{tenantId}/aggregates/hourly
// Tópico: /edge/{tenantId}/summary/daily
public IngestLecturaCommand parse(String topic, String payload) {
    String[] parts = topic.split("/");
    String tenantId = parts[2]; // índice 2 tras el leading "/"
    TipoAgregado agregado = resolveAgregado(topic);
    // parsear payload JSON → extraer deviceId, parcelaId, fincaId, tipo, valor, unidad, timestamp
    // ...
    return new IngestLecturaCommand(...);
}
```

### RabbitMQTelemetryPublisher

```java
@Component
@RequiredArgsConstructor
public class RabbitMQTelemetryPublisher implements TelemetryEventPublisher {

    private final RabbitTemplate rabbitTemplate;
    private final TelemetryIntegrationEventMapper mapper;

    @Value("${rabbitmq.exchange}")
    private String exchange;

    // Escucha el Domain Event interno y lo convierte en Integration Event hacia RabbitMQ
    @EventListener
    public void on(LecturaRecibidaEvent event) {
        TelemetryIntegrationEvent integrationEvent = mapper.toIntegrationEvent(event.getLectura());
        String routingKey = resolveRoutingKey(event.getLectura().getAgregado());
        rabbitTemplate.convertAndSend(exchange, routingKey, integrationEvent);
    }

    private String resolveRoutingKey(TipoAgregado agregado) {
        return switch (agregado) {
            case ALERT  -> "telemetry.alert";
            case HOURLY -> "telemetry.hourly";
            case DAILY  -> "telemetry.daily";
        };
    }
}
```

---

## Endpoints REST (Query Side — solo GET)

El `tenant_id` siempre del header `X-Tenant-ID`. **No hay POST/PUT/DELETE por HTTP.**

### GET /api/telemetry/{deviceId}/ultimo-valor
Último valor conocido de un dispositivo. Usado por el dashboard para mostrar estado actual.

**Query params opcionales:**
- `tipo` — filtra por tipo de lectura (`HUMEDAD_SUELO`, `TEMPERATURA`, etc.)

**Response 200:**
```json
{
  "deviceId": "ulid",
  "tipo": "HUMEDAD_SUELO",
  "valor": 18.5,
  "unidad": "%",
  "timestamp": "2026-06-01T10:00:00Z",
  "receivedAt": "2026-06-01T10:00:05Z"
}
```

---

### GET /api/telemetry/{deviceId}/historico
Histórico de lecturas para gráficas Chart.js en el dashboard.

**Query params:**
- `tipo` — requerido
- `desde` — ISO 8601, requerido
- `hasta` — ISO 8601, requerido
- `limite` — opcional, default 500, máximo 1000

**Response 200:**
```json
{
  "deviceId": "ulid",
  "tipo": "HUMEDAD_SUELO",
  "lecturas": [
    { "valor": 18.5, "timestamp": "2026-06-01T10:00:00Z" },
    { "valor": 19.2, "timestamp": "2026-06-01T09:00:00Z" }
  ]
}
```

---

### GET /api/telemetry/parcela/{parcelaId}/resumen
Último valor de cada sensor de la parcela. Usado por el frontend para calcular el semáforo del mapa.

**Response 200:**
```json
{
  "parcelaId": "ulid",
  "sensores": [
    { "deviceId": "ulid", "tipo": "HUMEDAD_SUELO", "valor": 18.5, "unidad": "%", "timestamp": "..." },
    { "deviceId": "ulid", "tipo": "TEMPERATURA",   "valor": 32.1, "unidad": "°C", "timestamp": "..." }
  ]
}
```

---

## Puertos del Dominio

### LecturaRepository (puerto de salida)

```java
public interface LecturaRepository {
    void save(LecturaSensor lectura);
    Optional<UltimoValorDto> findUltimoValor(String tenantId, String deviceId, TipoLectura tipo);
    HistoricoDto findHistorico(String tenantId, String deviceId, TipoLectura tipo, Instant desde, Instant hasta, int limite);
    List<UltimoValorDto> findResumenParcela(String tenantId, String parcelaId);
}
```

### TelemetryEventPublisher (puerto de salida)

```java
public interface TelemetryEventPublisher {
    // Implementado por RabbitMQTelemetryPublisher vía @EventListener — no se llama directamente
    // Se declara como puerto para documentar la dependencia y facilitar tests con mock
}
```

---

## Regla de Dependencias

```
api          → application (queries)              ✅
application  → domain (model, ports, events)      ✅
application  → infrastructure                     ❌ solo via interfaces (puertos)
infrastructure → domain (implementa puertos)      ✅
infrastructure → application (EventListener)      ✅ solo para @EventListener
domain       → nadie                              ✅ núcleo puro
```

---

## Reglas de Negocio

1. **Multi-tenant obligatorio** — todos los queries filtran por `tenantId`
2. **`tenantId` del tópico MQTT** en el command side — extraído del path del tópico, no de un header
3. **`tenantId` del header HTTP** en el query side — `X-Tenant-ID` inyectado por el API Gateway
4. **Solo lectura por HTTP** — ningún endpoint REST acepta escritura; toda ingesta es por MQTT
5. **Límite de histórico** — máximo 1000 registros por consulta para proteger TimescaleDB
6. **`timestamp` es el tiempo de la lectura en campo**, no de recepción — el edge lo incluye en el payload
7. **Telemetry Service no evalúa umbrales** — publica el valor crudo a RabbitMQ; Alert Service decide si genera alerta
8. **ULID en `LecturaEntity.id`** — generado en `LecturaMapper.toEntity()` con `UlidCreator.getUlid().toString()`; `LecturaSensor` también lleva su ULID asignado en el factory method `LecturaSensor.from(command)`

---

## Notas de Implementación

- **TimescaleDB hypertable** — Hibernate crea la tabla con `ddl-auto: update`; ejecutar `SELECT create_hypertable('lecturas_sensor', 'timestamp')` una sola vez manualmente tras el primer arranque
- **Spring Integration MQTT** — `MqttConfig` crea: `MqttPahoClientFactory`, `MessageChannel mqttInputChannel`, `MqttPahoMessageDrivenChannelAdapter` suscrito a los tres tópicos con wildcard `+`
- **`@ServiceActivator(inputChannel = "mqttInputChannel")`** en `MqttMessageListener` — mismo patrón que el ISC demo, Eclipse Paho sobre Spring Integration
- **RabbitMQ exchange tipo `topic`** — permite routing por `telemetry.alert`, `telemetry.hourly`, `telemetry.daily`; Alert Service solo se suscribe a `telemetry.alert`
- **`LecturaSensor` es inmutable** — usar constructor privado + factory method estático `LecturaSensor.from(IngestLecturaCommand command)` en lugar de Lombok `@Builder` para mantener el value object puro
- **`TelemetryContext` no usa `ThreadLocal`** — el command side es async (MQTT), no HTTP; el `tenantId` viaja dentro del `IngestLecturaCommand` explícitamente
- **`LecturaMapper`** separa claramente: `LecturaSensor → LecturaEntity` (para persistencia) y `LecturaEntity → LecturaDto` (para queries); nunca `LecturaEntity` sale de la capa de infraestructura
- **Queries con JPQL nativo** para aprovechar funciones TimescaleDB (`time_bucket`, `last`) en lugar de métodos derivados de Spring Data
