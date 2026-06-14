package es.upv.ditmar.agricloud.auth.dto;

import es.upv.ditmar.agricloud.auth.model.Role;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserResponse {

    private String id;
    private String email;
    private String nombre;
    private String apellidos;
    private Role rol;
    private String tenantId;
    private Instant createdAt;
}
