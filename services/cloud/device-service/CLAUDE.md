# CLAUDE.md — Device Service

## Descripción

Gestiona el ciclo de vida de los dispositivos IoT (sensores y actuadores) asociados a cada parcela.
Conoce **qué dispositivo es**, **dónde está** y **cuál es su estado y umbrales configurados**.
**No gestiona lecturas de sensores ni evalúa alertas** — eso es responsabilidad de Telemetry Service y Alert Service.

**Puerto:** 8083
**Paquete base:** `es.upv.ditmar.agricloud.device`
**Base de datos:** PostgreSQL + PostGIS — `agricloud_device`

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
    <artifactId>device-service</artifactId>
    <version>0.0.1-SNAPSHOT</version>
    <name>device-service</name>
    <description>Device Service — AgriCloud Platform</description>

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
        <dependency>
            <groupId>org.postgresql</groupId>
            <artifactId>postgresql</artifactId>
            <scope>runtime</scope>
        </dependency>
        <!-- Hibernate Spatial — soporte PostGIS para coordenadas GPS, sin dialect explícito en Hibernate 6 -->
        <dependency>
            <groupId>org.hibernate.orm</groupId>
            <artifactId>hibernate-spatial</artifactId>
        </dependency>
        <dependency>
            <groupId>org.projectlombok</groupId>
            <artifactId>lombok</artifactId>
            <optional>true</optional>
        </dependency>
        <!-- ULID — IDs ordenables por tiempo, mejor rendimiento de indexación que UUID -->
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
  port: 8083

spring:
  application:
    name: device-service
  datasource:
    url: jdbc:postgresql://${DB_HOST:localhost}:${DB_PORT:5432}/${DB_NAME:agricloud_device}
    username: ${DB_USER:agriuser}
    password: ${DB_PASSWORD:changeme}
    driver-class-name: org.postgresql.Driver
  jpa:
    hibernate:
      ddl-auto: update
    show-sql: false
    properties:
      hibernate:
        format_sql: true
        # Sin dialect explícito — Hibernate 6 + hibernate-spatial autodetecta PostgreSQL + PostGIS

tenant:
  header: X-Tenant-ID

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
    org.hibernate.spatial: INFO
```

---

## Modelo de Datos

### Enums

```java
public enum TipoDispositivo {
    SENSOR,
    ACTUADOR
}

public enum SubtipoDispositivo {
    // Sensores
    HUMEDAD_SUELO,
    TEMPERATURA,
    HUMEDAD_AIRE,
    LLUVIA,
    // Actuadores
    VALVULA,
    BOMBA
}

public enum EstadoDispositivo {
    REGISTRADO,    // recién creado, sin configurar
    CONFIGURADO,   // umbrales asignados, listo para activar
    ACTIVO,        // enviando/recibiendo datos
    INACTIVO,      // desactivado manualmente
    FALLO          // error detectado
}
```

### Entidad: Dispositivo

```java
@Entity
@Table(name = "dispositivos")
public class Dispositivo {
    @Id
    @Column(name = "id", updatable = false, nullable = false)
    private String id; // ULID

    @Column(name = "tenant_id", nullable = false)
    private String tenantId; // aislamiento multi-tenant

    @Column(name = "parcela_id", nullable = false)
    private String parcelaId; // FK lógica a parcelas.id (Farm Service)

    @Column(name = "finca_id", nullable = false)
    private String fincaId; // FK lógica a fincas.id — necesario para construir tópicos MQTT

    @Column(nullable = false)
    private String nombre; // nombre descriptivo, ej: "Sensor Humedad Zona Norte"

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TipoDispositivo tipo; // SENSOR | ACTUADOR

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private SubtipoDispositivo subtipo; // HUMEDAD_SUELO | TEMPERATURA | ... | VALVULA | BOMBA

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private EstadoDispositivo estado = EstadoDispositivo.REGISTRADO;

    // Coordenadas GPS — Point PostGIS para posicionamiento en mapa Leaflet
    @Column(columnDefinition = "geometry(Point, 4326)")
    private Point coordenadas; // org.locationtech.jts.geom.Point

    // Umbrales de alerta — solo relevantes para sensores
    @Column(name = "umbral_minimo")
    private Double umbralMinimo; // ej: humedad < 20% → alerta

    @Column(name = "umbral_maximo")
    private Double umbralMaximo; // ej: temperatura > 40° → alerta

    @Column
    private String descripcion;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @PrePersist
    public void prePersist() {
        if (this.id == null) {
            this.id = UlidCreator.getUlid().toString();
        }
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
    }

    @PreUpdate
    public void preUpdate() {
        this.updatedAt = LocalDateTime.now();
    }
}
```

**Nota sobre `fincaId`:** Se almacena en el dispositivo porque es necesario para construir los tópicos MQTT
(`/field/{tenantId}/{fincaId}/{parcelaId}/sensor/{deviceId}/...`). Evita llamadas a Farm Service en caliente.

---

## Endpoints REST

El `tenant_id` **nunca viene del body** — siempre del header `X-Tenant-ID` inyectado por el API Gateway.

---

### POST /api/devices
Registra un nuevo dispositivo en una parcela. Estado inicial: `REGISTRADO`.

**Headers:** `X-Tenant-ID: {tenantId}`

**Request Body:**
```json
{
  "parcelaId": "ulid-parcela",
  "fincaId": "ulid-finca",
  "nombre": "Sensor Humedad Zona Norte",
  "tipo": "SENSOR",
  "subtipo": "HUMEDAD_SUELO",
  "descripcion": "Sensor instalado en la esquina norte",
  "coordenadas": {
    "type": "Point",
    "coordinates": [0.0523, 39.9834]
  }
}
```

**Response 201:** `DispositivoResponse`

**Errores:**
- `400` — validación fallida o subtipo incompatible con tipo (ej: BOMBA con tipo SENSOR)
- `409` — ya existe un dispositivo con ese nombre en la misma parcela

---

### GET /api/devices
Lista todos los dispositivos del tenant. Soporta filtros opcionales por query params.

**Headers:** `X-Tenant-ID: {tenantId}`

**Query params opcionales:**
- `parcelaId` — filtra por parcela
- `fincaId` — filtra por finca
- `tipo` — `SENSOR` | `ACTUADOR`
- `estado` — `REGISTRADO` | `CONFIGURADO` | `ACTIVO` | `INACTIVO` | `FALLO`

**Response 200:** `List<DispositivoResponse>`

---

### GET /api/devices/{deviceId}
Obtiene el detalle de un dispositivo.

**Headers:** `X-Tenant-ID: {tenantId}`

**Response 200:** `DispositivoResponse`

**Errores:**
- `404` — dispositivo no encontrado o no pertenece al tenant

---

### PUT /api/devices/{deviceId}
Actualiza los datos de configuración de un dispositivo (nombre, descripción, coordenadas, umbrales).
No cambia el estado — para eso usar el endpoint de transición de estado.

**Headers:** `X-Tenant-ID: {tenantId}`

**Request Body:**
```json
{
  "nombre": "Sensor Humedad Zona Norte v2",
  "descripcion": "Reubicado tras riego",
  "coordenadas": {
    "type": "Point",
    "coordinates": [0.0525, 39.9836]
  },
  "umbralMinimo": 20.0,
  "umbralMaximo": 80.0
}
```

**Response 200:** `DispositivoResponse` actualizado

**Errores:**
- `404` — dispositivo no encontrado o no pertenece al tenant

---

### PATCH /api/devices/{deviceId}/estado
Transiciona el estado del dispositivo. Valida que la transición sea válida según el ciclo de vida.

**Headers:** `X-Tenant-ID: {tenantId}`

**Request Body:**
```json
{
  "estado": "ACTIVO"
}
```

**Transiciones válidas:**
```
REGISTRADO  → CONFIGURADO
CONFIGURADO → ACTIVO | INACTIVO
ACTIVO      → INACTIVO | FALLO
INACTIVO    → ACTIVO | REGISTRADO
FALLO       → REGISTRADO | INACTIVO
```

**Response 200:** `DispositivoResponse` con nuevo estado

**Errores:**
- `400` — transición de estado no permitida
- `404` — dispositivo no encontrado o no pertenece al tenant

---

### PATCH /api/devices/{deviceId}/umbrales
Actualiza únicamente los umbrales de alerta. Al configurar umbrales por primera vez,
si el estado es `REGISTRADO` lo transiciona automáticamente a `CONFIGURADO`.

**Headers:** `X-Tenant-ID: {tenantId}`

**Request Body:**
```json
{
  "umbralMinimo": 20.0,
  "umbralMaximo": 80.0
}
```

**Response 200:** `DispositivoResponse` actualizado

**Errores:**
- `400` — umbralMinimo >= umbralMaximo
- `404` — dispositivo no encontrado o no pertenece al tenant

---

### DELETE /api/devices/{deviceId}
Elimina un dispositivo. Solo permitido si el estado es `REGISTRADO`, `INACTIVO` o `FALLO`.

**Headers:** `X-Tenant-ID: {tenantId}`

**Response 204:** sin body

**Errores:**
- `400` — no se puede eliminar un dispositivo en estado `ACTIVO` o `CONFIGURADO`
- `404` — dispositivo no encontrado o no pertenece al tenant

---

### GET /api/devices/parcela/{parcelaId}
Shortcut para obtener todos los dispositivos de una parcela concreta.
Equivalente a `GET /api/devices?parcelaId={parcelaId}`.

**Headers:** `X-Tenant-ID: {tenantId}`

**Response 200:** `List<DispositivoResponse>`

---

## DTOs

### DispositivoRequest (POST)
```java
public class DispositivoRequest {
    @NotBlank
    private String parcelaId;

    @NotBlank
    private String fincaId;

    @NotBlank
    private String nombre;

    @NotNull
    private TipoDispositivo tipo;

    @NotNull
    private SubtipoDispositivo subtipo;

    private String descripcion;
    private GeoJsonPoint coordenadas; // puede ser null, se añade después
    private Double umbralMinimo;
    private Double umbralMaximo;
}
```

### DispositivoUpdateRequest (PUT)
```java
public class DispositivoUpdateRequest {
    @NotBlank
    private String nombre;

    private String descripcion;
    private GeoJsonPoint coordenadas;
    private Double umbralMinimo;
    private Double umbralMaximo;
}
```

### EstadoRequest (PATCH /estado)
```java
public class EstadoRequest {
    @NotNull
    private EstadoDispositivo estado;
}
```

### UmbralRequest (PATCH /umbrales)
```java
public class UmbralRequest {
    private Double umbralMinimo;
    private Double umbralMaximo;
}
```

### DispositivoResponse
```java
public class DispositivoResponse {
    private String id;
    private String tenantId;
    private String parcelaId;
    private String fincaId;
    private String nombre;
    private TipoDispositivo tipo;
    private SubtipoDispositivo subtipo;
    private EstadoDispositivo estado;
    private GeoJsonPoint coordenadas;
    private Double umbralMinimo;
    private Double umbralMaximo;
    private String descripcion;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
```

### GeoJsonPoint
DTO de conversión entre `org.locationtech.jts.geom.Point` (JTS/PostGIS) y GeoJSON para Leaflet.

```java
public class GeoJsonPoint {
    private String type = "Point";
    private double[] coordinates; // [longitud, latitud]
}
```

---

## Estructura de Paquetes

```
es.upv.ditmar.agricloud.device/
├── DeviceServiceApplication.java
├── config/
│   └── TenantConfig.java              — interceptor X-Tenant-ID → TenantContext
├── controller/
│   └── DeviceController.java          — todos los endpoints /api/devices/**
├── service/
│   └── DeviceService.java             — lógica de negocio + validación de transiciones
├── repository/
│   └── DeviceRepository.java          — queries filtradas por tenantId
├── model/
│   ├── Dispositivo.java               — entidad JPA con Point PostGIS
│   ├── TipoDispositivo.java           — enum SENSOR | ACTUADOR
│   ├── SubtipoDispositivo.java        — enum de subtipos
│   └── EstadoDispositivo.java         — enum del ciclo de vida
├── dto/
│   ├── DispositivoRequest.java
│   ├── DispositivoUpdateRequest.java
│   ├── EstadoRequest.java
│   ├── UmbralRequest.java
│   ├── DispositivoResponse.java
│   └── GeoJsonPoint.java
└── util/
    ├── GeoJsonConverter.java          — conversión Point JTS ↔ GeoJsonPoint DTO
    └── EstadoTransicionValidator.java — valida transiciones del ciclo de vida
```

---

## TenantContext

Mismo patrón que Farm Service — `ThreadLocal` inicializado por interceptor.

```java
public class TenantContext {
    private static final ThreadLocal<String> CURRENT_TENANT = new ThreadLocal<>();
    public static void setTenantId(String tenantId) { CURRENT_TENANT.set(tenantId); }
    public static String getTenantId() { return CURRENT_TENANT.get(); }
    public static void clear() { CURRENT_TENANT.remove(); }
}
```

---

## Validación de Compatibilidad Tipo/Subtipo

Al crear o actualizar un dispositivo, validar que el subtipo sea coherente con el tipo:

```
SENSOR  → HUMEDAD_SUELO | TEMPERATURA | HUMEDAD_AIRE | LLUVIA
ACTUADOR → VALVULA | BOMBA
```

Si no es compatible → `400 Bad Request` con mensaje descriptivo.
Esta validación se hace en `DeviceService`, no en el controlador.

---

## Ciclo de Vida del Dispositivo

```
REGISTRADO ──→ CONFIGURADO ──→ ACTIVO ──→ INACTIVO
     ↑               │            │           │
     └───────────────┴────────────┴──→ FALLO ─┘
```

Lógica encapsulada en `EstadoTransicionValidator`:

```java
public class EstadoTransicionValidator {
    private static final Map<EstadoDispositivo, Set<EstadoDispositivo>> TRANSICIONES_VALIDAS = Map.of(
        REGISTRADO,  Set.of(CONFIGURADO),
        CONFIGURADO, Set.of(ACTIVO, INACTIVO),
        ACTIVO,      Set.of(INACTIVO, FALLO),
        INACTIVO,    Set.of(ACTIVO, REGISTRADO),
        FALLO,       Set.of(REGISTRADO, INACTIVO)
    );

    public static boolean esValida(EstadoDispositivo actual, EstadoDispositivo nuevo) {
        return TRANSICIONES_VALIDAS.getOrDefault(actual, Set.of()).contains(nuevo);
    }
}
```

---

## Reglas de Negocio

1. **Multi-tenant obligatorio** — todos los repositorios filtran por `tenantId`
2. **`tenantId` desde el header** — siempre de `X-Tenant-ID`, nunca del body
3. **Compatibilidad tipo/subtipo** — validada en `DeviceService.create()` y `DeviceService.update()`
4. **Transiciones de estado** — solo las definidas en `EstadoTransicionValidator` son válidas; cualquier otra → `400`
5. **Auto-transición a CONFIGURADO** — al configurar umbrales por primera vez sobre un dispositivo en estado `REGISTRADO`, el estado pasa automáticamente a `CONFIGURADO`
6. **Restricción de borrado** — solo se puede eliminar en estado `REGISTRADO`, `INACTIVO` o `FALLO`; un dispositivo `ACTIVO` o `CONFIGURADO` no se puede borrar
7. **Nombre único por parcela** — no pueden existir dos dispositivos con el mismo nombre en la misma parcela del mismo tenant
8. **`fincaId` obligatorio** — necesario para construir tópicos MQTT; se valida en la creación
9. **Umbrales solo en sensores** — `umbralMinimo` y `umbralMaximo` solo tienen sentido para `tipo = SENSOR`; si se envían para un `ACTUADOR` se ignoran silenciosamente
10. **SRID 4326** — las coordenadas GPS se almacenan en WGS84; `GeometryFactory` siempre con SRID 4326
11. **Device Service no evalúa alertas** — conoce los umbrales pero no compara con valores de telemetría; eso es responsabilidad de Alert Service

---

## Notas de Implementación

- `Point` de JTS: `import org.locationtech.jts.geom.Point` — viene transitivamente con `hibernate-spatial`
- `GeometryFactory` como constante o bean: `new GeometryFactory(new PrecisionModel(), 4326)`
- Para crear un `Point`: `geometryFactory.createPoint(new Coordinate(longitud, latitud))` — orden `[lng, lat]`
- `@Column(columnDefinition = "geometry(Point, 4326)")` necesario para que Hibernate genere la columna PostGIS correctamente
- `hibernate-spatial` en Hibernate 6 **no requiere dialect explícito** — autodetectado con el driver PostgreSQL
- El repositorio usa métodos derivados de Spring Data:
  - `findByIdAndTenantId`
  - `findAllByTenantId`
  - `findAllByParcelaIdAndTenantId`
  - `findAllByFincaIdAndTenantId`
  - `existsByNombreAndParcelaIdAndTenantId`
- Para los filtros opcionales del `GET /api/devices`, usar `Specification<Dispositivo>` de Spring Data JPA en lugar de múltiples métodos derivados
- `@Transactional` en `DeviceService.configurarUmbrales()` para que la actualización de umbrales y el posible cambio de estado sean atómicos
- `TenantContext.clear()` en `afterCompletion` del interceptor para evitar leaks entre requests
