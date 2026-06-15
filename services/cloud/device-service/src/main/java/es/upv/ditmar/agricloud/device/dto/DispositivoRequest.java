package es.upv.ditmar.agricloud.device.dto;

import es.upv.ditmar.agricloud.device.model.SubtipoDispositivo;
import es.upv.ditmar.agricloud.device.model.TipoDispositivo;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class DispositivoRequest {

    @NotBlank(message = "El parcelaId es obligatorio")
    private String parcelaId;

    @NotBlank(message = "El fincaId es obligatorio")
    private String fincaId;

    @NotBlank(message = "El nombre es obligatorio")
    private String nombre;

    @NotNull(message = "El tipo es obligatorio")
    private TipoDispositivo tipo;

    @NotNull(message = "El subtipo es obligatorio")
    private SubtipoDispositivo subtipo;

    private String descripcion;
    private GeoJsonPoint coordenadas;
    private Double umbralMinimo;
    private Double umbralMaximo;
}