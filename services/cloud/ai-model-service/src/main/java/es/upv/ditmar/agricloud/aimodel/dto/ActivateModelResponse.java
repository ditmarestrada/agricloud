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
public class ActivateModelResponse {
    private String id;
    private String version;
    private ModelEstado estado;
    private Instant activatedAt;
    private boolean otaNotified;
}