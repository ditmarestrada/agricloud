# CLAUDE.md — Auth Service

## Descripción

Gestiona la identidad y el acceso a la plataforma AgriCloud.
Cada agricultor es un tenant independiente con aislamiento completo de datos.

**Puerto:** 8081
**Paquete base:** `es.upv.ditmar.agricloud.auth`
**Base de datos:** PostgreSQL — `agricloud_auth`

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
        <artifactId>spring-boot-starter-security</artifactId>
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
    <dependency>
        <groupId>io.jsonwebtoken</groupId>
        <artifactId>jjwt-api</artifactId>
        <version>0.12.6</version>
    </dependency>
    <dependency>
        <groupId>io.jsonwebtoken</groupId>
        <artifactId>jjwt-impl</artifactId>
        <version>0.12.6</version>
        <scope>runtime</scope>
    </dependency>
    <dependency>
        <groupId>io.jsonwebtoken</groupId>
        <artifactId>jjwt-jackson</artifactId>
        <version>0.12.6</version>
        <scope>runtime</scope>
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

### Entidad: Tenant

Representa la cuenta/explotación de un agricultor. Un tenant puede tener varios `User` asociados.

```java
@Entity
@Table(name = "tenants")
public class Tenant {
    @Id
    @Column(name = "id", updatable = false, nullable = false)
    private String id; // ULID — identifica al tenant en toda la plataforma

    @Column(nullable = false)
    private String nombre; // nombre del agricultor o de la explotación

    @Column(name = "created_at", nullable = false)
    private Instant createdAt; // UTC — SaaS multi-tenant requiere timestamps UTC

    @PrePersist
    public void prePersist() {
        if (this.id == null) {
            this.id = UlidCreator.getUlid().toString();
        }
        this.createdAt = Instant.now();
    }
}
```

### Entidad: User

```java
@Entity
@Table(name = "users")
public class User {
    @Id
    @Column(name = "id", updatable = false, nullable = false)
    private String id; // ULID

    @Column(unique = true, nullable = false)
    private String email;

    @Column(nullable = false)
    private String password; // BCrypt

    @Column(nullable = false)
    private String nombre;

    @Column(nullable = false)
    private String apellidos;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Role rol; // ADMIN_PLATAFORMA | AGRICULTOR

    @Column(name = "tenant_id", nullable = false)
    private String tenantId; // FK a tenants.id

    @Column(nullable = false)
    private Boolean activo = true;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt; // UTC

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt; // UTC

    @PrePersist
    public void prePersist() {
        if (this.id == null) {
            this.id = UlidCreator.getUlid().toString();
        }
        this.createdAt = Instant.now();
        this.updatedAt = Instant.now();
    }

    @PreUpdate
    public void preUpdate() {
        this.updatedAt = Instant.now();
    }
}
```

### Enum: Role

```java
public enum Role {
    ADMIN_PLATAFORMA,
    AGRICULTOR
}
```

---

## Endpoints REST

### POST /api/auth/register
Registra un nuevo agricultor. Crea un `Tenant` nuevo y un `User` asociado con rol `AGRICULTOR`.

**Request Body:**
```json
{
  "email": "agricultor@example.com",
  "password": "minimo8caracteres",
  "nombre": "Juan",
  "apellidos": "García López",
  "nombreExplotacion": "Finca Los Olivos"
}
```

**Response 201:**
```json
{
  "id": "ulid",
  "email": "agricultor@example.com",
  "nombre": "Juan",
  "apellidos": "García López",
  "rol": "AGRICULTOR",
  "tenantId": "ulid-del-tenant-creado",
  "createdAt": "2026-06-01T10:00:00Z"
}
```

**Errores:**
- `400` — validación fallida
- `409` — email ya registrado

---

### POST /api/auth/login
Autentica al agricultor y devuelve JWT.

**Request Body:**
```json
{
  "email": "agricultor@example.com",
  "password": "minimo8caracteres"
}
```

**Response 200:**
```json
{
  "token": "eyJhbGciOiJIUzI1NiJ9...",
  "tipo": "Bearer",
  "expiresIn": 86400000,
  "tenantId": "ulid-del-tenant",
  "rol": "AGRICULTOR",
  "nombre": "Juan"
}
```

**Errores:**
- `401` — credenciales incorrectas
- `403` — cuenta desactivada

---

### GET /api/auth/me
Devuelve los datos del usuario autenticado.

**Headers:** `Authorization: Bearer <token>`

**Response 200:**
```json
{
  "id": "ulid",
  "email": "agricultor@example.com",
  "nombre": "Juan",
  "apellidos": "García López",
  "rol": "AGRICULTOR",
  "tenantId": "ulid",
  "createdAt": "2026-06-01T10:00:00Z"
}
```

---

### PUT /api/auth/me
Actualiza los datos del usuario autenticado.

**Headers:** `Authorization: Bearer <token>`

**Request Body:**
```json
{
  "nombre": "Juan",
  "apellidos": "García López"
}
```

**Response 200:** UserResponse actualizado

---

## DTOs

```
dto/
├── RegisterRequest.java      — email, password, nombre, apellidos, nombreExplotacion
├── LoginRequest.java         — email, password
├── TokenResponse.java        — token, tipo, expiresIn, tenantId, rol, nombre
├── UserResponse.java         — id, email, nombre, apellidos, rol, tenantId, createdAt (Instant)
└── UpdateProfileRequest.java — nombre, apellidos
```

### UserResponse.java
```java
@Data
@Builder
public class UserResponse {
    private String id;
    private String email;
    private String nombre;
    private String apellidos;
    private Role rol;
    private String tenantId;
    private Instant createdAt; // UTC — el frontend formatea según timezone del usuario
}
```

---

## Estructura de Paquetes

```
es.upv.ditmar.agricloud.auth/
├── AuthServiceApplication.java
├── config/
│   ├── SecurityConfig.java       — Spring Security, BCrypt, rutas públicas/privadas
│   └── JwtConfig.java            — propiedades JWT desde application.yaml
├── controller/
│   └── AuthController.java       — endpoints /api/auth/**
├── service/
│   ├── AuthService.java          — lógica de registro (@Transactional) y login
│   └── JwtService.java           — generación y validación de tokens JWT
├── repository/
│   ├── UserRepository.java       — findByEmail, existsByEmail
│   └── TenantRepository.java     — CRUD básico de tenants
├── model/
│   ├── User.java                 — entidad JPA con Instant
│   ├── Tenant.java               — entidad JPA con Instant
│   └── Role.java                 — enum ADMIN_PLATAFORMA | AGRICULTOR
└── dto/
    ├── RegisterRequest.java
    ├── LoginRequest.java
    ├── TokenResponse.java
    ├── UserResponse.java         — createdAt como Instant
    └── UpdateProfileRequest.java
```

---

## Contenido del JWT

```json
{
  "sub": "ulid-del-user",
  "tenantId": "ulid-del-tenant",
  "rol": "AGRICULTOR",
  "nombre": "Juan",
  "iat": 1234567890,
  "exp": 1234654290
}
```

El `tenantId` es el claim más importante — el API Gateway lo extrae y lo reenvía como header `X-Tenant-ID` a todos los microservicios downstream.

---

## Reglas de Negocio

1. **Registro transaccional** — `AuthService.register()` es `@Transactional`: crea primero el `Tenant`, luego el `User`. Si falla cualquiera, rollback de ambos.
2. **Un tenant puede tener varios usuarios** — `tenant_id` en `User` no es único, permite añadir empleados en el futuro.
3. **Password** almacenado con BCrypt — nunca en texto plano.
4. **Email** único en toda la plataforma.
5. **Rol por defecto** al registrarse: `AGRICULTOR`.
6. **`ADMIN_PLATAFORMA`** solo asignable manualmente en BD — no via API.
7. **Rutas públicas** — `/api/auth/register` y `/api/auth/login` no requieren JWT.
8. **Timestamps en UTC** — usar `Instant.now()` siempre, nunca `LocalDateTime.now()`.

---

## application.yaml

```yaml
server:
  port: 8081

spring:
  application:
    name: auth-service
  datasource:
    url: jdbc:postgresql://${DB_HOST:localhost}:${DB_PORT:5432}/${DB_NAME:agricloud_auth}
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
        jdbc:
          time_zone: UTC

jwt:
  secret: ${JWT_SECRET:changeme_min32chars_random_string}
  expiration-ms: ${JWT_EXPIRATION_MS:86400000}

management:
  endpoints:
    web:
      exposure:
        include: health,info
  endpoint:
    health:
      show-details: always
```

---

## Notas de Implementación

- **ULID** — `UlidCreator.getUlid().toString()` en `@PrePersist`, nunca `@GeneratedValue`
- **Instant** — todos los timestamps son `Instant` (UTC). Importar `java.time.Instant`
- **`hibernate.jdbc.time_zone: UTC`** — obligatorio en `application.yaml` para que Hibernate serialice `Instant` correctamente a PostgreSQL
- **`AuthService.register()`** — `@Transactional`, crea `Tenant` primero, luego `User` con el `tenantId` del tenant creado
- **`JwtService`** — reutilizable: el API Gateway usa la misma lógica de validación con la misma clave secreta
- **`SecurityConfig`** — `SessionCreationPolicy.STATELESS`, sin CSRF, rutas públicas explícitas
- **`UserResponse.createdAt`** — tipo `Instant`; el frontend Angular formatea a la zona horaria local del agricultor
