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

## Decisión de Arquitectura: Rutas en Código Java (no en YAML)

Spring Cloud Gateway Server **WebMVC** (no reactivo/WebFlux) no soporta declarar
filtros custom referenciándolos por nombre en `application.yaml` — a diferencia
de la variante reactiva clásica de Spring Cloud Gateway. La única forma de aplicar
un `HandlerFilterFunction` propio (como la validación de JWT) es definiendo las
rutas como beans `RouterFunction<ServerResponse>` en Java.

Por eso, **todas las rutas viven en `RouteConfig.java`**, no en `application.yaml`.
El `application.yaml` ya no contiene la sección `spring.cloud.gateway.mvc.routes`.

La portabilidad entre entornos (local → K3s test → K3s producción) se mantiene
igual que con YAML: los hosts de cada microservicio se inyectan vía `@Value`
con variables de entorno y valor por defecto `localhost`, igual que antes.

---

## Dependencias Maven

```xml
<dependencies>
    <dependency>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-actuator</artifactId>
    </dependency>
    <dependency>
        <groupId>org.springframework.cloud</groupId>
        <artifactId>spring-cloud-starter-gateway-server-webmvc</artifactId>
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
    <!-- JWT validation en el gateway -->
    <dependency>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-security</artifactId>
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

<properties>
    <java.version>21</java.version>
    <spring-cloud.version>2025.0.2</spring-cloud.version>
</properties>

<dependencyManagement>
    <dependencies>
        <dependency>
            <groupId>org.springframework.cloud</groupId>
            <artifactId>spring-cloud-dependencies</artifactId>
            <version>${spring-cloud.version}</version>
            <type>pom</type>
            <scope>import</scope>
        </dependency>
    </dependencies>
</dependencyManagement>
```

> Spring Cloud 2025.0.2 está alineado con Spring Boot 3.5.13; el proyecto usa
> Spring Boot 3.5.14 (patch superior). Diferencia de patch sin incompatibilidad
> conocida, pero anotada aquí por si surge algún conflicto de versión transitiva.

---

## Rutas Configuradas (en código, no en YAML)

| Ruta | Servicio destino | Puerto | Bean en RouteConfig |
|---|---|---|---|
| `/api/auth/**` | auth-service | 8081 | `authServiceRoute()` |
| `/api/farms/**` | farm-service | 8082 | `farmServiceRoute()` |
| `/api/devices/**` | device-service | 8083 | `deviceServiceRoute()` |
| `/api/telemetry/**` | telemetry-service | 8084 | `telemetryServiceRoute()` |
| `/api/alerts/**` | alert-service | 8085 | `alertServiceRoute()` |
| `/api/models/**` | ai-model-service | 8086 | `aiModelServiceRoute()` |

**Rutas públicas** (no requieren JWT, definidas en `JwtAuthFilterFunction.PUBLIC_PATHS`):
- `POST /api/auth/register`
- `POST /api/auth/login`
- `GET /actuator/health`

`/actuator/**` no se reenvía a ningún microservicio — lo expone Spring Boot
Actuator directamente en el propio Gateway (puerto 8080).

---

## Estructura de Paquetes

```
es.upv.ditmar.agricloud.gateway/
├── ApiGatewayApplication.java
├── config/
│   ├── RouteConfig.java            — define las 6 rutas como beans RouterFunction
│   └── SecurityConfig.java         — Spring Security en modo permitAll (JWT lo gestiona el filtro de Gateway)
├── filter/
│   └── JwtAuthFilterFunction.java  — HandlerFilterFunction: valida JWT + añade headers X-Tenant-ID/X-User-Id/X-User-Rol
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
RouteConfig — RouterFunction farmServiceRoute()
    ↓
JwtAuthFilterFunction.filter(request, next)
├── ¿Ruta pública? → SÍ → next.handle(request) sin validar
├── ¿Header Authorization ausente o sin "Bearer "? → 401 (respuesta directa, sin next)
├── ¿Token inválido/expirado (JwtException)? → 401 (respuesta directa, sin next)
└── Token OK → construye ServerRequest mutada con headers:
        X-Tenant-ID: {tenantId del JWT}
        X-User-Id: {sub del JWT}
        X-User-Rol: {rol del JWT}
        ↓
    next.handle(mutatedRequest)
        ↓
HandlerFunctions.http("http://farm-service-host:8082") reenvía la petición mutada
        ↓
farm-service lee X-Tenant-ID y filtra datos
        ↓
Response → Cliente
```

---

## JwtService

```java
package es.upv.ditmar.agricloud.gateway.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import javax.crypto.SecretKey;

@Service
public class JwtService {

    private final SecretKey secretKey;

    public JwtService(@Value("${jwt.secret}") String secret) {
        this.secretKey = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    public Claims validateAndExtract(String token) throws JwtException {
        return Jwts.parser()
                .verifyWith(secretKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    public String extractTenantId(Claims claims) {
        return claims.get("tenantId", String.class);
    }

    public String extractRol(Claims claims) {
        return claims.get("rol", String.class);
    }

    public String extractUserId(Claims claims) {
        return claims.getSubject();
    }
}
```

Paridad total con el `JwtService` de `auth-service`: mismo algoritmo HMAC, mismo
formato de claims (`tenantId`, `rol`, `sub`), mismo `jwt.secret` por variable de
entorno. El Gateway solo valida — nunca genera tokens.

---

## JwtAuthFilterFunction

```java
package es.upv.ditmar.agricloud.gateway.filter;

import es.upv.ditmar.agricloud.gateway.security.JwtService;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.function.HandlerFilterFunction;
import org.springframework.web.servlet.function.HandlerFunction;
import org.springframework.web.servlet.function.ServerRequest;
import org.springframework.web.servlet.function.ServerResponse;

import java.util.List;

@Component
public class JwtAuthFilterFunction implements HandlerFilterFunction<ServerResponse, ServerResponse> {

    private static final List<String> PUBLIC_PATHS = List.of(
            "/api/auth/register",
            "/api/auth/login",
            "/actuator/health"
    );

    private final JwtService jwtService;

    public JwtAuthFilterFunction(JwtService jwtService) {
        this.jwtService = jwtService;
    }

    @Override
    public ServerResponse filter(ServerRequest request, HandlerFunction<ServerResponse> next) throws Exception {
        String path = request.path();

        if (isPublicPath(path)) {
            return next.handle(request);
        }

        String authHeader = request.headers().firstHeader("Authorization");
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return unauthorized("Falta el header Authorization con Bearer token");
        }

        String token = authHeader.substring(7);

        try {
            Claims claims = jwtService.validateAndExtract(token);

            ServerRequest mutatedRequest = ServerRequest.from(request)
                    .header("X-Tenant-ID", jwtService.extractTenantId(claims))
                    .header("X-User-Id", jwtService.extractUserId(claims))
                    .header("X-User-Rol", jwtService.extractRol(claims))
                    .build();

            return next.handle(mutatedRequest);

        } catch (JwtException e) {
            return unauthorized("Token JWT inválido o expirado");
        }
    }

    private boolean isPublicPath(String path) {
        return PUBLIC_PATHS.stream().anyMatch(path::startsWith);
    }

    private ServerResponse unauthorized(String mensaje) throws Exception {
        return ServerResponse.status(401)
                .contentType(MediaType.APPLICATION_JSON)
                .body(new ErrorBody("UNAUTHORIZED", mensaje));
    }

    private record ErrorBody(String code, String message) {}
}
```

**Por qué no usa `@RestControllerAdvice`/excepciones para el 401:** en Gateway
Server MVC, las excepciones lanzadas dentro de un `HandlerFilterFunction` no son
interceptadas por `@RestControllerAdvice` de forma fiable, porque las rutas no
pasan por el `DispatcherServlet` con controladores anotados tradicionales. Por
eso el filtro construye y devuelve el `ServerResponse.status(401)` directamente,
cortando la cadena sin llamar a `next.handle(...)`, en vez de lanzar una excepción.

**Por qué `HandlerFilterFunction` y no un filtro "before" puro
(`Function<ServerRequest, ServerRequest>`):** un filtro "before" solo puede
transformar la request, no puede cortar la cadena ni devolver una respuesta de
error — no sirve para devolver 401. `HandlerFilterFunction` da acceso a `next`,
permitiendo decidir si continuar o responder directamente.

---

## RouteConfig

```java
package es.upv.ditmar.agricloud.gateway.config;

import es.upv.ditmar.agricloud.gateway.filter.JwtAuthFilterFunction;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.server.mvc.handler.HandlerFunctions;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.function.RequestPredicates;
import org.springframework.web.servlet.function.RouterFunction;
import org.springframework.web.servlet.function.RouterFunctions;
import org.springframework.web.servlet.function.ServerResponse;

@Configuration
public class RouteConfig {

    @Value("${AUTH_SERVICE_HOST:localhost}")
    private String authServiceHost;

    @Value("${FARM_SERVICE_HOST:localhost}")
    private String farmServiceHost;

    @Value("${DEVICE_SERVICE_HOST:localhost}")
    private String deviceServiceHost;

    @Value("${TELEMETRY_SERVICE_HOST:localhost}")
    private String telemetryServiceHost;

    @Value("${ALERT_SERVICE_HOST:localhost}")
    private String alertServiceHost;

    @Value("${AI_MODEL_SERVICE_HOST:localhost}")
    private String aiModelServiceHost;

    private final JwtAuthFilterFunction jwtAuthFilterFunction;

    public RouteConfig(JwtAuthFilterFunction jwtAuthFilterFunction) {
        this.jwtAuthFilterFunction = jwtAuthFilterFunction;
    }

    @Bean
    public RouterFunction<ServerResponse> authServiceRoute() {
        return RouterFunctions.route()
                .route(RequestPredicates.path("/api/auth/**"),
                        HandlerFunctions.http("http://" + authServiceHost + ":8081"))
                .filter(jwtAuthFilterFunction)
                .build();
    }

    @Bean
    public RouterFunction<ServerResponse> farmServiceRoute() {
        return RouterFunctions.route()
                .route(RequestPredicates.path("/api/farms/**"),
                        HandlerFunctions.http("http://" + farmServiceHost + ":8082"))
                .filter(jwtAuthFilterFunction)
                .build();
    }

    @Bean
    public RouterFunction<ServerResponse> deviceServiceRoute() {
        return RouterFunctions.route()
                .route(RequestPredicates.path("/api/devices/**"),
                        HandlerFunctions.http("http://" + deviceServiceHost + ":8083"))
                .filter(jwtAuthFilterFunction)
                .build();
    }

    @Bean
    public RouterFunction<ServerResponse> telemetryServiceRoute() {
        return RouterFunctions.route()
                .route(RequestPredicates.path("/api/telemetry/**"),
                        HandlerFunctions.http("http://" + telemetryServiceHost + ":8084"))
                .filter(jwtAuthFilterFunction)
                .build();
    }

    @Bean
    public RouterFunction<ServerResponse> alertServiceRoute() {
        return RouterFunctions.route()
                .route(RequestPredicates.path("/api/alerts/**"),
                        HandlerFunctions.http("http://" + alertServiceHost + ":8085"))
                .filter(jwtAuthFilterFunction)
                .build();
    }

    @Bean
    public RouterFunction<ServerResponse> aiModelServiceRoute() {
        return RouterFunctions.route()
                .route(RequestPredicates.path("/api/models/**"),
                        HandlerFunctions.http("http://" + aiModelServiceHost + ":8086"))
                .filter(jwtAuthFilterFunction)
                .build();
    }
}
```

Cada ruta es un bean `RouterFunction` independiente — Spring Cloud Gateway MVC
los combina automáticamente, no requiere registro manual en una lista.

---

## SecurityConfig

```java
package es.upv.ditmar.agricloud.gateway.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;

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
                .anyRequest().permitAll()
            )
            .httpBasic(httpBasic -> httpBasic.disable())
            .formLogin(formLogin -> formLogin.disable());

        return http.build();
    }
}
```

**Por qué `permitAll()` en todo:** la autorización real la hace
`JwtAuthFilterFunction` dentro de la cadena de Gateway MVC (RouterFunction), no
Spring Security. Poner `anyRequest().authenticated()` aquí exigiría un mecanismo
de autenticación de Spring Security que no existe en este proyecto (no hay
`UserDetailsService` ni `AuthenticationProvider`), y todas las peticiones
fallarían con 403 antes de llegar siquiera a las rutas del Gateway. Este
`SecurityConfig` solo desactiva las protecciones por defecto (CSRF, sesiones,
login form) que no aplican a un gateway stateless.

---

## Reglas de Negocio

1. **Stateless** — sin sesiones, solo JWT
2. **Rutas públicas** — `/api/auth/register`, `/api/auth/login` y `/actuator/health` no requieren JWT (lista en `JwtAuthFilterFunction.PUBLIC_PATHS`)
3. **Header `X-Tenant-ID`** — se añade en TODAS las peticiones autenticadas — los microservicios confían en él
4. **No almacena datos** — no tiene BD propia
5. **El JWT secret debe coincidir** con el de `auth-service` — ambos usan la misma clave (`JWT_SECRET`)
6. **No usa ULID** — no tiene entidades JPA
7. **Las rutas viven en código Java (`RouteConfig`), no en YAML** — necesario para poder aplicar `JwtAuthFilterFunction` como filtro custom; Gateway MVC no soporta filtros custom declarados por nombre en `application.yaml`
8. **Portabilidad entre entornos vía variables de entorno** — cada host de microservicio se inyecta con `@Value("${X_SERVICE_HOST:localhost}")`; cambiar de entorno (local → K3s test → K3s producción) no requiere recompilar, solo definir las variables de entorno correspondientes en el Deployment de K8s

---

## application.yaml

```yaml
server:
  port: 8080

spring:
  application:
    name: api-gateway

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

Ya no contiene la sección `spring.cloud.gateway.mvc.routes` — las rutas se
definen en `RouteConfig.java`. Las variables `AUTH_SERVICE_HOST`,
`FARM_SERVICE_HOST`, etc. ya no se leen desde el YAML; se inyectan directamente
vía `@Value` en `RouteConfig`, pero siguen resolviéndose desde el mismo origen
(variables de entorno del sistema, contenedor, o Pod de K3s).

---

## Notas de Implementación

- `RouteConfig`, `JwtAuthFilterFunction` y `SecurityConfig` ya están implementados — ver código completo en las secciones anteriores
- El `JwtService` del gateway es idéntico en lógica de validación al de `auth-service` — candidato a extraerse a una librería compartida en trabajo futuro, pero para el alcance del TFM se mantiene duplicado
- `spring-cloud-starter-gateway-server-webmvc` es la variante MVC (no reactiva) — compatible con Spring Security MVC estándar, pero **incompatible con el patrón de filtros nombrados en YAML** de la variante clásica de Spring Cloud Gateway
- No añadir `spring-boot-starter-web` — ya viene incluido en `gateway-server-webmvc`
- Si una ruta devuelve `500` de forma inesperada al reenviar la petición, revisar si se necesita un bean `RestClient.Builder` explícito — hay casos documentados donde `HandlerFunctions.http("http://host:puerto")` requiere ese bean según la configuración de auto-configuración resuelta
- Spring Cloud 2025.0.2 deshabilita por defecto el procesamiento de headers `X-Forwarded-*`/`Forwarded`; no afecta a este Gateway porque no se usa reenvío de IP real, pero tenerlo en cuenta si se añade esa funcionalidad más adelante
