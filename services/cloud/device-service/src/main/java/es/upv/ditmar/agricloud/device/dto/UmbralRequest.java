package es.upv.ditmar.agricloud.device.dto;

import lombok.Data;

@Data
public class UmbralRequest {

    private Double umbralMinimo;
    private Double umbralMaximo;
}