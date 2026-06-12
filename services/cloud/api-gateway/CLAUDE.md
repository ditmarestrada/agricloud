# CLAUDE.md — API Gateway

## Descripción

Punto de entrada único a la plataforma AgriCloud.
Valida el JWT en cada petición, extrae el `tenantId` y lo reenvía
como header `X-Tenant-ID` a los microservicios downstream.
No tiene base de datos propia — solo enruta y valida.

**Puerto:** 8080
**Paquete base:** `es.upv.ditmar.agricloud.gateway`
**Base de datos:** Ninguna

---

## Dependencias Maven

```xml
<dependencies>
    <dependency>
        <groupId>org.springframework.cloud</groupId>
        <artifactId>spring-cloud-starter-gateway-server-webmvc</artifactId>
    </dependency>
    <dependency>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-security</artifactId>
    </dependency>
    <dependency>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-actuator</artifactId>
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
</dependencies>

<dependencyManagement>
    <dependencies>
        <dependency>
            <groupId>org.springframework.cloud</groupId>
            <artifactId>spring-cloud-dependencies</artifactId>
            <version>2025.0.2</version>
            <type>pom</type>
            <scope>import</scope>
        </dependency>
    </dependencies>
</dependencyManagement>
```

---

## Rutas Configuradas

| Ruta | Servicio destino | Puerto |
|---|---|---|
| `/api/auth/**` | auth-service | 8081 |
| `/api/farms/**` | farm-service | 8082 |
| `/api/devices/**` | device-service | 8083 |
| `/api/telemetry/**` | telemetry-service | 8084 |
| `/api/alerts/**` | alert-service | 8085 |
| `/api/models/**` | ai-model-service | 8086 |

**Rutas públicas** (no requieren JWT):
- `POST /api/auth/register`
- `POST /api/auth/login`
- `GET /actuator/health`

---

## Estructura de Paquetes

```
es.upv.ditmar.agricloud.gateway/
├── ApiGatewayApplication.java
├── config/
│   ├── SecurityConfig.java         — configura rutas públicas y privadas
│   ├── GatewayConfig.java          — filtros globales de las rutas
│   └── JwtConfig.java              — propiedades JWT desde application.yaml
├── filter/
│   ├── JwtAuthFilter.java          — valida JWT + extrae tenantId + añade X-Tenant-ID header
│   └── RateLimitFilter.java        — limita peticiones por IP (opcional)
└── security/
    └── JwtService.java             — valida token y extrae claims (tenantId, rol, sub)
```

---

## Flujo de una Petición

```
Cliente (Angular)
    ↓
GET /api/farms/fincas
Authorization: Bearer <JWT>
    ↓
API Gateway — JwtAuthFilter
├── ¿Token presente? → NO → 401 Unauthorized
├── ¿Token válido? → NO → 401 Unauthorized
├── ¿Token expirado? → SI → 401 Unauthorized
└── Token OK → extrae claims
        ↓
Añade headers:
    X-Tenant-ID: {tenantId del JWT}
    X-User-Id: {sub del JWT}
    X-User-Rol: {rol del JWT}
        ↓
Reenvía a farm-service:8082/api/farms/fincas
        ↓
farm-service lee X-Tenant-ID y filtra datos
        ↓
Response → Cliente
```

---

## Implementación JwtAuthFilter

```java
@Component
public class JwtAuthFilter implements Filter {

    @Autowired
    private JwtService jwtService;

    // Rutas que NO requieren JWT
    private static final List<String> PUBLIC_PATHS = List.of(
        "/api/auth/register",
        "/api/auth/login",
        "/actuator/health"
    );

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain) {
        HttpServletRequest httpRequest = (HttpServletRequest) request;
        HttpServletResponse httpResponse = (HttpServletResponse) response;

        String path = httpRequest.getRequestURI();

        // Rutas públicas — pasar sin validar
        if (PUBLIC_PATHS.stream().anyMatch(path::startsWith)) {
            chain.doFilter(request, response);
            return;
        }

        // Extraer token del header Authorization
        String authHeader = httpRequest.getHeader("Authorization");
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            httpResponse.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            return;
        }

        String token = authHeader.substring(7);

        try {
            Claims claims = jwtService.validateAndExtract(token);
            // Añadir claims como headers para los microservicios downstream
            MutableHttpServletRequest mutableRequest = new MutableHttpServletRequest(httpRequest);
            mutableRequest.putHeader("X-Tenant-ID", claims.get("tenantId", String.class));
            mutableRequest.putHeader("X-User-Id", claims.getSubject());
            mutableRequest.putHeader("X-User-Rol", claims.get("rol", String.class));
            chain.doFilter(mutableRequest, response);
        } catch (JwtException e) {
            httpResponse.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        }
    }
}
```

---

## Implementación JwtService

```java
@Service
public class JwtService {

    @Value("${jwt.secret}")
    private String secret;

    public Claims validateAndExtract(String token) {
        return Jwts.parser()
            .verifyWith(Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8)))
            .build()
            .parseSignedClaims(token)
            .getPayload();
    }
}
```

---

## SecurityConfig

```java
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            .csrf(csrf -> csrf.disable())
            .sessionManagement(session ->
                session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/api/auth/register", "/api/auth/login").permitAll()
                .requestMatchers("/actuator/**").permitAll()
                .anyRequest().authenticated()
            );
        return http.build();
    }
}
```

---

## Reglas de Negocio

1. **Stateless** — sin sesiones, solo JWT
2. **Rutas públicas** — `/api/auth/register`, `/api/auth/login` y `/actuator/health` no requieren JWT
3. **Header `X-Tenant-ID`** — se añade en TODAS las peticiones autenticadas — los microservicios confían en él
4. **No almacena datos** — no tiene BD propia
5. **El JWT secret debe coincidir** con el de `auth-service` — ambos usan la misma clave
6. **No usa ULID** — no tiene entidades JPA

---

## application.yaml

```yaml
server:
  port: 8080

spring:
  application:
    name: api-gateway
  cloud:
    gateway:
      mvc:
        routes:
          - id: auth-service
            uri: http://${AUTH_SERVICE_HOST:localhost}:8081
            predicates:
              - Path=/api/auth/**
          - id: farm-service
            uri: http://${FARM_SERVICE_HOST:localhost}:8082
            predicates:
              - Path=/api/farms/**
          - id: device-service
            uri: http://${DEVICE_SERVICE_HOST:localhost}:8083
            predicates:
              - Path=/api/devices/**
          - id: telemetry-service
            uri: http://${TELEMETRY_SERVICE_HOST:localhost}:8084
            predicates:
              - Path=/api/telemetry/**
          - id: alert-service
            uri: http://${ALERT_SERVICE_HOST:localhost}:8085
            predicates:
              - Path=/api/alerts/**
          - id: ai-model-service
            uri: http://${AI_MODEL_SERVICE_HOST:localhost}:8086
            predicates:
              - Path=/api/models/**

jwt:
  secret: ${JWT_SECRET:changeme_min32chars_random_string}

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
    org.springframework.cloud.gateway: INFO
```

---

## Notas de Implementación

- Usar `MutableHttpServletRequest` (wrapper de `HttpServletRequest`) para añadir headers a la petición antes de reenviarla
- El `JwtService` del gateway es idéntico al de `auth-service` — considera extraerlo a una librería compartida en el futuro
- `spring-cloud-starter-gateway-server-webmvc` es la variante MVC (no reactiva) — compatible con Spring Security MVC estándar
- No añadir `spring-boot-starter-web` — ya viene incluido en `gateway-server-webmvc`
