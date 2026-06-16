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
1. **Dos adaptadores de entrada heterogéneos** — MQTT (ingesta) y HTTP REST (consulta frontend)
2. **Separación natural command/query** — la escritura nunca viene por HTTP y la lectura nunca viene por MQTT
3. **Aislamiento del dominio** — `LecturaSensor` como Entity del dominio con comportamiento propio, independiente de JPA y de Spring
4. **Testabilidad** — los handlers de aplicación son POJOs sin dependencias de infraestructura
5. **CommandBus/QueryBus** — desacopla los adaptadores de entrada de los handlers concretos

---

## Convención Lombok por tipo DDD

| Clase | Tipo DDD | Lombok |
|---|---|---|
| `LecturaSensor` | **Entity** (tiene ID ULID) | `@Getter @AllArgsConstructor` |
| `LecturaRecibidaEvent` | Value Object (sin ID) | `@Value` |
| `TelemetryIntegrationEvent` | DTO de integración | `@Data @Builder` |
| `IngestLecturaCommand` | Value Object (sin ID) | `@Value` |
| `GetUltimoValorQuery` | Value Object (sin ID) | `@Value` |
| `GetHistoricoQuery` | Value Object (sin ID) | `@Value` |
| `GetResumenParcelaQuery` | Value Object (sin ID) | `@Value` |
| `LecturaEntity` | Entidad JPA (infraestructura) | `@Data @Builder` |
| DTOs de aplicación | DTOs mutables | `@Data @Builder` |
| Responses de API | DTOs mutables | `@Data @Builder` |

**Regla:** `@Value` solo para Value Objects sin ID. `@Getter @AllArgsConstructor` para Entities del dominio inmutables. `@Data @Builder` para entidades JPA y DTOs.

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
│   │   ├── LecturaSensor.java              ← Entity del dominio (tiene ID, comportamiento)
│   │   ├── TipoLectura.java                ← enum
│   │   └── TipoAgregado.java               ← enum ALERT | HOURLY | DAILY
│   ├── port/
│   │   ├── LecturaRepository.java          ← puerto de salida (interfaz)
│   │   └── TelemetryEventPublisher.java    ← puerto de salida hacia RabbitMQ (interfaz)
│   └── event/
│       ├── LecturaRecibidaEvent.java       ← Domain Event (@Value — sin ID)
│       └── TelemetryIntegrationEvent.java  ← Integration Event (sale a RabbitMQ)
│
├── application/
│   ├── command/
│   │   ├── Command.java                    ← interfaz marcadora
│   │   ├── CommandHandler.java             ← interfaz genérica
│   │   ├── CommandBus.java                 ← resuelve handler por tipo via Spring context
│   │   ├── IngestLecturaCommand.java       ← @Value (Value Object, sin ID)
│   │   └── IngestLecturaCommandHandler.java
│   ├── query/
│   │   ├── Query.java                      ← interfaz marcadora
│   │   ├── QueryHandler.java               ← interfaz genérica
│   │   ├── QueryBus.java                   ← resuelve handler por tipo via Spring context
│   │   ├── GetUltimoValorQuery.java        ← @Value (Value Object, sin ID)
│   │   ├── GetUltimoValorQueryHandler.java
│   │   ├── GetHistoricoQuery.java          ← @Value (Value Object, sin ID)
│   │   ├── GetHistoricoQueryHandler.java
│   │   ├── GetResumenParcelaQuery.java     ← @Value (Value Object, sin ID)
│   │   └── GetResumenParcelaQueryHandler.java
│   └── dto/
│       ├── UltimoValorDto.java
│       ├── HistoricoDto.java
│       └── ResumenParcelaDto.java
│
├── infrastructure/                         ← adaptadores de SALIDA
│   ├── persistence/
│   │   ├── TimescaleLecturaRepository.java ← implementa domain/port/LecturaRepository
│   │   ├── LecturaEntity.java              ← entidad JPA (@Entity aquí, no en domain)
│   │   └── LecturaMapper.java              ← LecturaEntity ↔ LecturaSensor
│   ├── messaging/
│   │   └── outbound/
│   │       ├── RabbitMQTelemetryPublisher.java
│   │       └── TelemetryIntegrationEventMapper.java
│   └── config/
│       ├── MqttConfig.java
│       ├── RabbitMQConfig.java
│       └── JpaConfig.java
│
└── adapter/                                ← adaptadores de ENTRADA
    ├── api/                                ← adaptador HTTP REST
    │   ├── controller/
    │   │   └── TelemetryQueryController.java  ← solo GET, usa QueryBus
    │   ├── dto/
    │   │   ├── request/HistoricoRequest.java
    │   │   └── response/
    │   │       ├── UltimoValorResponse.java
    │   │       ├── HistoricoResponse.java
    │   │       └── ResumenParcelaResponse.java
    │   ├── mapper/TelemetryApiMapper.java
    │   └── config/
    │       ├── TenantContext.java
    │       └── TenantConfig.java
    └── mqtt/                               ← adaptador MQTT
        ├── MqttMessageListener.java        ← @ServiceActivator → CommandBus
        └── MqttPayloadParser.java
```

---

## Modelo de Dominio

### LecturaSensor (Entity del dominio)

```java
@Getter
@AllArgsConstructor
public class LecturaSensor {
    private final String id;          // ULID — identidad propia → es Entity, no Value Object
    private final String tenantId;
    private final String deviceId;
    private final String parcelaId;
    private final String fincaId;
    private final TipoLectura tipo;
    private final TipoAgregado agregado;
    private final Double valor;
    private final String unidad;
    private final Instant timestamp;  // momento de la lectura en campo
    private final Instant receivedAt; // momento de recepción en cloud

    public static LecturaSensor from(IngestLecturaCommand command) {
        return new LecturaSensor(
                UlidCreator.getUlid().toString(),
                command.getTenantId(),
                command.getDeviceId(),
                command.getParcelaId(),
                command.getFincaId(),
                command.getTipo(),
                command.getAgregado(),
                command.getValor(),
                command.getUnidad(),
                command.getTimestamp(),
                Instant.now()
        );
    }

    // Comportamiento del dominio — evita clase anémica
    public boolean esCritica() {
        return agregado == TipoAgregado.ALERT;
    }

    public boolean esAgregadoHorario() {
        return agregado == TipoAgregado.HOURLY;
    }

    public boolean esAgregadoDiario() {
        return agregado == TipoAgregado.DAILY;
    }
}
```

### Eventos de Dominio

```java
// Domain Event — Value Object (@Value), sin ID
@Value
public class LecturaRecibidaEvent {
    LecturaSensor lectura;
    Instant occurredAt;
}

// Integration Event — sale a RabbitMQ
@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class TelemetryIntegrationEvent {
    private String tenantId;
    private String deviceId;
    private String parcelaId;
    private String fincaId;
    private String tipo;      // TipoLectura como String
    private String agregado;  // TipoAgregado como String
    private Double valor;
    private String unidad;
    private Instant timestamp;
}
```

---

## Capa de Aplicación

### CommandBus / QueryBus

```java
@Component
@RequiredArgsConstructor
public class CommandBus {
    private final ApplicationContext context;

    @SuppressWarnings("unchecked")
    public <R> R dispatch(Command<R> command) {
        Map<String, CommandHandler> handlers = context.getBeansOfType(CommandHandler.class);
        CommandHandler<Command<R>, R> handler = handlers.values().stream()
                .filter(h -> {
                    Class<?>[] generics = GenericTypeResolver.resolveTypeArguments(
                            h.getClass(), CommandHandler.class);
                    return generics != null && generics[0].equals(command.getClass());
                })
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException(
                        "No handler found for: " + command.getClass().getSimpleName()));
        return handler.handle(command);
    }
}
// QueryBus — mismo patrón con QueryHandler
```

### IngestLecturaCommandHandler

```java
@Component
@RequiredArgsConstructor
public class IngestLecturaCommandHandler implements CommandHandler<IngestLecturaCommand, Void> {

    private final LecturaRepository lecturaRepository;
    private final ApplicationEventPublisher eventPublisher;

    @Override
    @Transactional
    public Void handle(IngestLecturaCommand command) {
        LecturaSensor lectura = LecturaSensor.from(command);
        lecturaRepository.save(lectura);
        eventPublisher.publishEvent(new LecturaRecibidaEvent(lectura, Instant.now()));
        return null;
    }
}
```

---

## Capa de Infraestructura

### LecturaEntity

```java
// Entidad JPA — en infrastructure, no en domain
// Los decoradores @Entity, @Column son detalles de infraestructura
@Entity
@Table(name = "lecturas_sensor")
@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class LecturaEntity {
    @Id
    @Column(name = "id", updatable = false, nullable = false)
    private String id;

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
    private Instant timestamp; // clave de particionado del hypertable

    @Column(name = "received_at", nullable = false)
    private Instant receivedAt;
}
```

**TimescaleDB:** Ejecutar una sola vez tras el primer arranque:
```sql
SELECT create_hypertable('lecturas_sensor', 'timestamp', if_not_exists => TRUE);
```

### RabbitMQTelemetryPublisher

```java
@Component
@RequiredArgsConstructor
public class RabbitMQTelemetryPublisher implements TelemetryEventPublisher {

    private final RabbitTemplate rabbitTemplate;
    private final TelemetryIntegrationEventMapper mapper;

    @EventListener
    public void on(LecturaRecibidaEvent event) {
        LecturaSensor lectura = event.getLectura();
        TelemetryIntegrationEvent integrationEvent = mapper.toIntegrationEvent(lectura);

        // Usa comportamiento de la Entity — no switch externo
        String routingKey;
        if (lectura.esCritica())              routingKey = routingKeyAlert;
        else if (lectura.esAgregadoHorario()) routingKey = routingKeyHourly;
        else                                  routingKey = routingKeyDaily;

        rabbitTemplate.convertAndSend(exchange, routingKey, integrationEvent);
    }
}
```

---

## Adaptadores de Entrada

### adapter/mqtt

```java
@Component
@RequiredArgsConstructor
public class MqttMessageListener {
    private final CommandBus commandBus;
    private final MqttPayloadParser payloadParser;

    @ServiceActivator(inputChannel = "mqttInputChannel")
    public void handleMessage(Message<String> message) {
        String topic = message.getHeaders().get(MqttHeaders.RECEIVED_TOPIC, String.class);
        IngestLecturaCommand command = payloadParser.parse(topic, message.getPayload());
        commandBus.dispatch(command);
    }
}
```

### adapter/api

```java
@RestController
@RequestMapping("/api/telemetry")
@RequiredArgsConstructor
public class TelemetryQueryController {
    private final QueryBus queryBus;
    private final TelemetryApiMapper apiMapper;

    @GetMapping("/{deviceId}/ultimo-valor")
    public ResponseEntity<UltimoValorResponse> getUltimoValor(
            @PathVariable String deviceId,
            @RequestParam(required = false) TipoLectura tipo) {
        Optional<UltimoValorDto> result = queryBus.dispatch(
                new GetUltimoValorQuery(TenantContext.getTenantId(), deviceId, tipo));
        return result.map(apiMapper::toUltimoValorResponse)
                     .map(ResponseEntity::ok)
                     .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/{deviceId}/historico")
    public ResponseEntity<HistoricoResponse> getHistorico(
            @PathVariable String deviceId, @Valid HistoricoRequest request) {
        HistoricoDto dto = queryBus.dispatch(new GetHistoricoQuery(
                TenantContext.getTenantId(), deviceId, request.getTipo(),
                request.getDesde(), request.getHasta(), request.getLimite()));
        return ResponseEntity.ok(apiMapper.toHistoricoResponse(dto));
    }

    @GetMapping("/parcela/{parcelaId}/resumen")
    public ResponseEntity<ResumenParcelaResponse> getResumenParcela(@PathVariable String parcelaId) {
        ResumenParcelaDto dto = queryBus.dispatch(
                new GetResumenParcelaQuery(TenantContext.getTenantId(), parcelaId));
        return ResponseEntity.ok(apiMapper.toResumenParcelaResponse(dto));
    }
}
```

---

## Regla de Dependencias

```
adapter/api  → application (QueryBus)             ✅
adapter/mqtt → application (CommandBus)           ✅
application  → domain (model, ports, events)      ✅
application  → infrastructure                     ❌ solo via interfaces (puertos)
infrastructure → domain (implementa puertos)      ✅
infrastructure → application (@EventListener)     ✅ solo RabbitMQTelemetryPublisher
domain       → nadie                              ✅ núcleo puro
```

---

## Reglas de Negocio

1. **Multi-tenant obligatorio** — todos los queries filtran por `tenantId`
2. **`tenantId` del tópico MQTT** en el command side — extraído del path, no de un header
3. **`tenantId` del header HTTP** en el query side — `X-Tenant-ID` inyectado por el API Gateway
4. **Solo lectura por HTTP** — ningún endpoint REST acepta escritura; toda ingesta es por MQTT
5. **Límite de histórico** — máximo 1000 registros por consulta para proteger TimescaleDB
6. **`timestamp` es el tiempo de la lectura en campo** — el edge lo incluye en el payload
7. **Telemetry Service no evalúa umbrales** — publica valor crudo a RabbitMQ; Alert Service decide
8. **ULID generado en `LecturaSensor.from()`** — factory method es la única forma de crear la Entity

---

## Notas de Implementación

- **`LecturaSensor` es Entity, no Value Object** — tiene ID (ULID), usar `@Getter @AllArgsConstructor`, no `@Value`
- **`@Value` de Lombok** — solo para Commands, Queries y Events que no tienen ID propio
- **`LecturaEntity` en `infrastructure/persistence/`** — los decoradores JPA (`@Entity`, `@Column`) son detalles de infraestructura que no pertenecen al dominio
- **`LecturaSensor` tiene comportamiento** — `esCritica()`, `esAgregadoHorario()`, `esAgregadoDiario()` evitan clases anémicas y centralizan la lógica en el dominio
- **TimescaleDB hypertable** — `SELECT create_hypertable('lecturas_sensor', 'timestamp', if_not_exists => TRUE)` una sola vez tras el primer arranque
- **`hibernate.jdbc.time_zone: UTC`** — todos los campos `Instant` se almacenan en UTC
- **`TenantContext` solo en query side** — el command side (MQTT) es async; `tenantId` viaja dentro del comando
- **Queries con SQL nativo** — `DISTINCT ON` de PostgreSQL para eficiencia en TimescaleDB
