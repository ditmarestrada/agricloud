package es.upv.ditmar.agricloud.aimodel.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

@Data
public class AiModelUploadRequest {

    @NotBlank(message = "La versión es requerida")
    @Pattern(regexp = "^v\\d+\\.\\d+\\.\\d+$", message = "Formato de versión inválido. Ejemplo: v1.0.0")
    private String version;

    @NotBlank(message = "El nombre es requerido")
    private String nombre;

    private String descripcion;
}