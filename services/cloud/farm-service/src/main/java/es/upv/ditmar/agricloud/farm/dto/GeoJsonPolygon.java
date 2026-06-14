package es.upv.ditmar.agricloud.farm.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class GeoJsonPolygon {

    @Builder.Default
    private String type = "Polygon";
    private double[][][] coordinates;
}