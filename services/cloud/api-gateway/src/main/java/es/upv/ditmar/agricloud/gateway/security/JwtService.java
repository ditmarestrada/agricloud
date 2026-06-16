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

    /**
     * Valida la firma y expiración del token, y devuelve sus claims.
     * Lanza JwtException (o una subclase: ExpiredJwtException, SignatureException, etc.)
     * si el token es inválido, está manipulado o ha expirado.
     */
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