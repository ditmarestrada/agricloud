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

    // Rutas que NO requieren JWT — coincide con SecurityConfig de auth-service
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