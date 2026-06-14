package es.upv.ditmar.agricloud.farm.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class FincaRequest {

    @NotBlank(message = "El nombre es obligatorio")
    private String nombre;

    private String descripcion;
    private String ubicacion;
    private GeoJsonPolygon poligono; // opcional — puede añadirse después via PUT
}