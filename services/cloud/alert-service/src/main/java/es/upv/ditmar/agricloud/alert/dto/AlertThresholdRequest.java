package es.upv.ditmar.agricloud.alert.dto;

import es.upv.ditmar.agricloud.alert.model.TipoSensor;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class AlertThresholdRequest {

    @NotBlank
    private String deviceId;

    @NotNull
    private TipoSensor tipoSensor;

    private Double valorMinimo;
    private Double valorMaximo;
}