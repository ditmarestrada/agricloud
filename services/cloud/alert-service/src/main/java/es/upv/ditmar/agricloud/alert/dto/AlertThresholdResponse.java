package es.upv.ditmar.agricloud.alert.dto;

import es.upv.ditmar.agricloud.alert.model.TipoSensor;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class AlertThresholdResponse {
    private String id;
    private String deviceId;
    private TipoSensor tipoSensor;
    private Double valorMinimo;
    private Double valorMaximo;
    private Boolean activo;
}