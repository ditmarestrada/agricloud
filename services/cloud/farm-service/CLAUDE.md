# CLAUDE.md — Farm Service

## Descripción

Gestiona la digitalización geoespacial de las explotaciones agrícolas.
Constituye el núcleo del gemelo digital ligero: fincas, parcelas y su representación en mapa.
**No gestiona dispositivos, sensores ni alertas** — eso es responsabilidad de Device Service y Alert Service.

**Puerto:** 8082
**Paquete base:** `es.upv.ditmar.agricloud.farm`
**Base de datos:** PostgreSQL + PostGIS — `agricloud_farm`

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
		<relativePath/> <!-- lookup parent from repository -->
	</parent>
	<groupId>es.upv.ditmar</groupId>
	<artifactId>farm-service</artifactId>
	<version>0.0.1-SNAPSHOT</version>
	<name>farm-service</name>
	<description>farm-service</description>
	<url/>
	<licenses>
		<license/>
	</licenses>
	<developers>
		<developer/>
	</developers>
	<scm>
		<connection/>
		<developerConnection/>
		<tag/>
		<url/>
	</scm>
	<properties>
		<java.version>21</java.version>
	</properties>
	<dependencies>
		<dependency>
			<groupId>org.springframework.boot</groupId>
			<artifactId>spring-boot-starter-actuator</artifactId>
		</dependency>
		<dependency>
			<groupId>org.springframework.boot</groupId>
			<artifactId>spring-boot-starter-data-jpa</artifactId>
		</dependency>
		<dependency>
			<groupId>org.springframework.boot</groupId>
			<artifactId>spring-boot-starter-web</artifactId>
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
			<groupId>org.springframework.boot</groupId>
			<artifactId>spring-boot-starter-test</artifactId>
			<scope>test</scope>
		</dependency>
		<dependency>
			<groupId>org.springframework.boot</groupId>
			<artifactId>spring-boot-starter-validation</artifactId>
		</dependency>
		<!-- Hibernate Spatial — soporte PostGIS integrado en Hibernate 6, no requiere dialect explícito -->
        <dependency>
            <groupId>org.hibernate.orm</groupId>
            <artifactId>hibernate-spatial</artifactId>
        </dependency>
        <!-- ULID — IDs ordenables por tiempo, mejor rendimiento de indexación que UUID -->
        <dependency>
            <groupId>com.github.f4b6a3</groupId>
            <artifactId>ulid-creator</artifactId>
            <version>5.2.3</version>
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
						<goals>
							<goal>compile</goal>
						</goals>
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
						<goals>
							<goal>testCompile</goal>
						</goals>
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
  port: 8082

spring:
  application:
    name: farm-service
  datasource:
    url: jdbc:postgresql://${DB_HOST:localhost}:${DB_PORT:5432}/${DB_NAME:agricloud_farm}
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
        include: health,info,metrics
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

### Geometría PostGIS

Se usa `org.locationtech.jts.geom.Polygon` de JTS (incluido en `hibernate-spatial`).
Hibernate 6 mapea automáticamente `Polygon` a la columna `geometry(Polygon, 4326)` en PostGIS.
**SRID 4326** — coordenadas WGS84, compatible con Leaflet.js y GeoJSON estándar.

### Entidad: Finca

```java
@Entity
@Table(name = "fincas")
public class Finca {
    @Id
    @Column(name = "id", updatable = false, nullable = false)
    private String id; // ULID

    @Column(name = "tenant_id", nullable = false)
    private String tenantId; // FK lógica al tenant — aislamiento multi-tenant

    @Column(nullable = false)
    private String nombre;

    @Column
    private String descripcion;

    @Column
    private String ubicacion; // descripción textual de ubicación (municipio, provincia...)

    @Column(columnDefinition = "geometry(Polygon, 4326)")
    private Polygon poligono; // geometría PostGIS — dibujado en Leaflet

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

### Entidad: Parcela

```java
@Entity
@Table(name = "parcelas")
public class Parcela {
    @Id
    @Column(name = "id", updatable = false, nullable = false)
    private String id; // ULID

    @Column(name = "tenant_id", nullable = false)
    private String tenantId; // aislamiento multi-tenant

    @Column(name = "finca_id", nullable = false)
    private String fincaId; // FK lógica a fincas.id — sin @ManyToOne para evitar joins implícitos

    @Column(nullable = false)
    private String nombre;

    @Column(name = "tipo_cultivo")
    private String tipoCultivo; // ej: "tomate", "vid", "olivo", "cereal"

    @Column(columnDefinition = "geometry(Polygon, 4326)")
    private Polygon poligono; // geometría PostGIS — dibujado dentro de la finca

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

**Nota:** Se usa FK lógica (`fincaId` como `String`) en lugar de `@ManyToOne` para mantener consistencia con el patrón del resto de microservicios y evitar joins implícitos que compliquen las consultas multi-tenant.

---

## Endpoints REST

El `tenant_id` **nunca viene del body** — siempre del header `X-Tenant-ID` inyectado por el API Gateway desde el JWT.

---

### Fincas

#### POST /api/farms
Crea una nueva finca para el tenant autenticado.

**Headers:** `X-Tenant-ID: {tenantId}`

**Request Body:**
```json
{
  "nombre": "Finca Los Olivos",
  "descripcion": "Finca principal en Castellón",
  "ubicacion": "Castellón de la Plana, Castellón",
  "poligono": {
    "type": "Polygon",
    "coordinates": [[[0.05, 39.98], [0.06, 39.98], [0.06, 39.99], [0.05, 39.99], [0.05, 39.98]]]
  }
}
```

**Response 201:** `FincaResponse`

**Errores:**
- `400` — validación fallida o GeoJSON inválido
- `409` — ya existe una finca con ese nombre para el mismo tenant

---

#### GET /api/farms
Lista todas las fincas del tenant autenticado.

**Headers:** `X-Tenant-ID: {tenantId}`

**Response 200:** `List<FincaResponse>`

---

#### GET /api/farms/{fincaId}
Obtiene el detalle de una finca.

**Headers:** `X-Tenant-ID: {tenantId}`

**Response 200:** `FincaResponse`

**Errores:**
- `404` — finca no encontrada o no pertenece al tenant

---

#### PUT /api/farms/{fincaId}
Actualiza los datos de una finca.

**Headers:** `X-Tenant-ID: {tenantId}`

**Request Body:**
```json
{
  "nombre": "Finca Los Olivos Norte",
  "descripcion": "Descripción actualizada",
  "ubicacion": "Castellón de la Plana, Castellón",
  "poligono": {
    "type": "Polygon",
    "coordinates": [[[0.05, 39.98], [0.06, 39.98], [0.06, 39.99], [0.05, 39.99], [0.05, 39.98]]]
  }
}
```

**Response 200:** `FincaResponse` actualizado

**Errores:**
- `404` — finca no encontrada o no pertenece al tenant
- `409` — nombre duplicado para el mismo tenant

---

#### DELETE /api/farms/{fincaId}
Elimina una finca y todas sus parcelas (cascade lógico).

**Headers:** `X-Tenant-ID: {tenantId}`

**Response 204:** sin body

**Errores:**
- `404` — finca no encontrada o no pertenece al tenant

---

### Parcelas

#### POST /api/farms/{fincaId}/parcelas
Crea una nueva parcela dentro de una finca.

**Headers:** `X-Tenant-ID: {tenantId}`

**Request Body:**
```json
{
  "nombre": "Parcela Norte",
  "tipoCultivo": "olivo",
  "poligono": {
    "type": "Polygon",
    "coordinates": [[[0.051, 39.981], [0.055, 39.981], [0.055, 39.985], [0.051, 39.985], [0.051, 39.981]]]
  }
}
```

**Response 201:** `ParcelaResponse`

**Errores:**
- `400` — validación fallida o GeoJSON inválido
- `404` — finca no encontrada o no pertenece al tenant
- `409` — ya existe una parcela con ese nombre en la misma finca

---

#### GET /api/farms/{fincaId}/parcelas
Lista todas las parcelas de una finca.

**Headers:** `X-Tenant-ID: {tenantId}`

**Response 200:** `List<ParcelaResponse>`

**Errores:**
- `404` — finca no encontrada o no pertenece al tenant

---

#### GET /api/farms/{fincaId}/parcelas/{parcelaId}
Obtiene el detalle de una parcela.

**Headers:** `X-Tenant-ID: {tenantId}`

**Response 200:** `ParcelaResponse`

**Errores:**
- `404` — parcela no encontrada, no pertenece a la finca, o la finca no pertenece al tenant

---

#### PUT /api/farms/{fincaId}/parcelas/{parcelaId}
Actualiza los datos de una parcela.

**Headers:** `X-Tenant-ID: {tenantId}`

**Request Body:**
```json
{
  "nombre": "Parcela Norte Ampliada",
  "tipoCultivo": "olivo",
  "poligono": {
    "type": "Polygon",
    "coordinates": [[[0.051, 39.981], [0.056, 39.981], [0.056, 39.986], [0.051, 39.986], [0.051, 39.981]]]
  }
}
```

**Response 200:** `ParcelaResponse` actualizado

**Errores:**
- `404` — parcela o finca no encontrada / no pertenece al tenant
- `409` — nombre duplicado en la misma finca

---

#### DELETE /api/farms/{fincaId}/parcelas/{parcelaId}
Elimina una parcela.

**Headers:** `X-Tenant-ID: {tenantId}`

**Response 204:** sin body

**Errores:**
- `404` — parcela o finca no encontrada / no pertenece al tenant

---

## DTOs

### FincaRequest (POST y PUT)
```java
public class FincaRequest {
    @NotBlank
    private String nombre;

    private String descripcion;
    private String ubicacion;
    private GeoJsonPolygon poligono; // puede ser null si aún no se dibuja en mapa
}
```

### FincaResponse
```java
public class FincaResponse {
    private String id;
    private String tenantId;
    private String nombre;
    private String descripcion;
    private String ubicacion;
    private GeoJsonPolygon poligono;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
```

### ParcelaRequest (POST y PUT)
```java
public class ParcelaRequest {
    @NotBlank
    private String nombre;

    private String tipoCultivo;
    private GeoJsonPolygon poligono; // puede ser null
}
```

### ParcelaResponse
```java
public class ParcelaResponse {
    private String id;
    private String tenantId;
    private String fincaId;
    private String nombre;
    private String tipoCultivo;
    private GeoJsonPolygon poligono;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
```

### GeoJsonPolygon
DTO de conversión entre `org.locationtech.jts.geom.Polygon` (JTS/PostGIS) y el formato GeoJSON que espera Leaflet.

```java
public class GeoJsonPolygon {
    private String type = "Polygon";               // siempre "Polygon"
    private double[][][] coordinates;              // [[[lng, lat], ...]]
}
```

**Conversión en el servicio:**
- `GeoJsonPolygon → Polygon (JTS)`: construir con `GeometryFactory(PrecisionModel(), 4326)`, coordenadas en orden `[lng, lat]`
- `Polygon (JTS) → GeoJsonPolygon`: extraer coordenadas del `Polygon.getExteriorRing()`
- La conversión se encapsula en una clase utilitaria `GeoJsonConverter`

---

## Estructura de Paquetes

```
es.upv.ditmar.agricloud.farm/
├── FarmServiceApplication.java
├── config/
│   └── TenantConfig.java             — lee header X-Tenant-ID y lo expone via TenantContext
├── controller/
│   ├── FincaController.java          — endpoints /api/farms/**
│   └── ParcelaController.java        — endpoints /api/farms/{fincaId}/parcelas/**
├── service/
│   ├── FincaService.java             — lógica de negocio de fincas
│   └── ParcelaService.java           — lógica de negocio de parcelas
├── repository/
│   ├── FincaRepository.java          — findByIdAndTenantId, findAllByTenantId, existsByNombreAndTenantId
│   └── ParcelaRepository.java        — findByIdAndFincaIdAndTenantId, findAllByFincaIdAndTenantId
├── model/
│   ├── Finca.java                    — entidad JPA con Polygon PostGIS
│   └── Parcela.java                  — entidad JPA con Polygon PostGIS
├── dto/
│   ├── FincaRequest.java
│   ├── FincaResponse.java
│   ├── ParcelaRequest.java
│   ├── ParcelaResponse.java
│   └── GeoJsonPolygon.java
└── util/
    └── GeoJsonConverter.java         — conversión Polygon JTS ↔ GeoJsonPolygon DTO
```

---

## TenantContext

Clase utilitaria para propagar el `tenantId` del header al servicio sin pasarlo como parámetro en cada método.

```java
public class TenantContext {
    private static final ThreadLocal<String> CURRENT_TENANT = new ThreadLocal<>();

    public static void setTenantId(String tenantId) { CURRENT_TENANT.set(tenantId); }
    public static String getTenantId() { return CURRENT_TENANT.get(); }
    public static void clear() { CURRENT_TENANT.remove(); }
}
```

Se inicializa en un `HandlerInterceptor` que lee el header `X-Tenant-ID` en cada request y lo limpia en `afterCompletion`.

---

## Reglas de Negocio

1. **Multi-tenant obligatorio** — todos los repositorios filtran por `tenantId`. Nunca se devuelve ni modifica una entidad de otro tenant, aunque se conozca el ID
2. **`tenantId` desde el header** — siempre de `X-Tenant-ID`, nunca del body del request
3. **Cascade lógico en delete de finca** — al eliminar una finca, `FincaService` llama a `ParcelaRepository.deleteAllByFincaIdAndTenantId()` antes de eliminar la finca
4. **Polígono opcional en creación** — se puede crear una finca o parcela sin polígono (null) y añadirlo después via PUT. Esto permite el flujo: crear → dibujar en mapa → guardar
5. **Validación de pertenencia en parcelas** — antes de operar sobre una parcela, verificar que la finca existe y pertenece al tenant. Responder `404` si no (no revelar existencia de recursos de otros tenants)
6. **Nombre único por tenant en fincas** — no pueden existir dos fincas con el mismo nombre para el mismo tenant
7. **Nombre único por finca en parcelas** — no pueden existir dos parcelas con el mismo nombre dentro de la misma finca
8. **SRID 4326** — todas las geometrías se almacenan en WGS84. La `GeometryFactory` siempre se instancia con SRID 4326
9. **Farm Service no conoce dispositivos** — no hace ninguna llamada a Device Service ni Alert Service. El estado del semáforo del mapa viene de Alert Service vía WebSocket al frontend

---

## Notas de Implementación

- `hibernate-spatial` en Hibernate 6 (Spring Boot 3.x) **no requiere dialect explícito** — se autodetecta con el driver PostgreSQL. No añadir `PostgisPG10Dialect` ni similar
- `Polygon` de JTS: `import org.locationtech.jts.geom.Polygon` — viene transitivamente con `hibernate-spatial`
- `GeometryFactory` se instancia una sola vez como bean Spring o constante: `new GeometryFactory(new PrecisionModel(), 4326)`
- Coordenadas GeoJSON estándar: `[longitud, latitud]` — Leaflet usa `[latitud, longitud]`, la conversión es responsabilidad del frontend
- `@Column(columnDefinition = "geometry(Polygon, 4326)")` es necesario para que Hibernate genere la columna PostGIS correctamente con `ddl-auto: update`
- `TenantContext.clear()` **debe llamarse en `afterCompletion`** del interceptor para evitar leaks entre requests en el pool de hilos
- Los repositorios usan métodos derivados de Spring Data: `findByIdAndTenantId`, `findAllByTenantId`, `existsByNombreAndTenantId`, etc. — sin queries JPQL manuales salvo necesidad
- `@Transactional` en `FincaService.delete()` para garantizar que el delete de parcelas y el de finca son atómicos
