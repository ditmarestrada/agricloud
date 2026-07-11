package es.upv.ditmar.agricloud.alert.dto;

import lombok.Data;

@Data
public class DeviceThresholdDto {
    private String deviceId;
    private String subtipo;
    private Double umbralMinimo;
    private Double umbralMaximo;
    private Boolean tieneUmbrales;
}