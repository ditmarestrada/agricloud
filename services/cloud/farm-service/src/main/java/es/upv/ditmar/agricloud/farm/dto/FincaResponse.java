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
public class FincaResponse {

    private String id;
    private String tenantId;
    private String nombre;
    private String descripcion;
    private String ubicacion;
    private GeoJsonPolygon poligono;
    private Instant createdAt;
    private Instant updatedAt;
}