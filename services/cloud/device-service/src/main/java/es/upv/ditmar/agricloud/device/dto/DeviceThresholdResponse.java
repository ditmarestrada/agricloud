package es.upv.ditmar.agricloud.device.dto;

import es.upv.ditmar.agricloud.device.model.SubtipoDispositivo;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class DeviceThresholdResponse {
    private String deviceId;
    private SubtipoDispositivo subtipo;
    private Double umbralMinimo;
    private Double umbralMaximo;
    private Boolean tieneUmbrales; // true si al menos uno no es null
}