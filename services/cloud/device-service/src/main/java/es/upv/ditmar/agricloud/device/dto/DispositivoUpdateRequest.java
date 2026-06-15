package es.upv.ditmar.agricloud.device.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class DispositivoUpdateRequest {

    @NotBlank(message = "El nombre es obligatorio")
    private String nombre;

    private String descripcion;
    private GeoJsonPoint coordenadas;
    private Double umbralMinimo;
    private Double umbralMaximo;
}
