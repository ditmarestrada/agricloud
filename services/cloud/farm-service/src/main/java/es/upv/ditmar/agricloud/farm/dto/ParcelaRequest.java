package es.upv.ditmar.agricloud.farm.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class ParcelaRequest {

    @NotBlank(message = "El nombre es obligatorio")
    private String nombre;

    private String tipoCultivo;
    private GeoJsonPolygon poligono; // opcional
}