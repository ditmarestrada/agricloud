package es.upv.ditmar.agricloud.device.dto;

import es.upv.ditmar.agricloud.device.model.EstadoDispositivo;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class EstadoRequest {

    @NotNull(message = "El estado es obligatorio")
    private EstadoDispositivo estado;
}