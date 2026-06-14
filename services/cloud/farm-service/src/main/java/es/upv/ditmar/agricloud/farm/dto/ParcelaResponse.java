package es.upv.ditmar.agricloud.farm.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ParcelaResponse {

    private String id;
    private String tenantId;
    private String fincaId;
    private String nombre;
    private String tipoCultivo;
    private GeoJsonPolygon poligono;
    private Instant createdAt;
    private Instant updatedAt;
}