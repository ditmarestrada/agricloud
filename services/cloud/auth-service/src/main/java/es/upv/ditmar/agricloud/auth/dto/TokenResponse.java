package es.upv.ditmar.agricloud.auth.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TokenResponse {

    private String token;
    private String tipo;
    private long expiresIn;
    private String tenantId;
    private String rol;
    private String nombre;
}