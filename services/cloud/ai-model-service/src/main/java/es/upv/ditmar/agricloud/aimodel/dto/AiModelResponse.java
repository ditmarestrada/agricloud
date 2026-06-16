package es.upv.ditmar.agricloud.aimodel.dto;

import es.upv.ditmar.agricloud.aimodel.model.ModelEstado;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AiModelResponse {
    private String id;
    private String tenantId;
    private String version;
    private String nombre;
    private String descripcion;
    private Long fileSize;
    private String checksum;
    private ModelEstado estado;
    private Instant createdAt;
    private Instant activatedAt;
}