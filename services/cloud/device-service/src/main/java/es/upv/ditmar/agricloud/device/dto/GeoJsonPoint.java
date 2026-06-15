package es.upv.ditmar.agricloud.device.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class GeoJsonPoint {

    @Builder.Default
    private String type = "Point";
    private double[] coordinates; // [longitud, latitud]
}