package es.upv.ditmar.agricloud.edge.ingestion.dto;

import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@NoArgsConstructor
public class SensorReadingDto {
    private Double valor;
    private String unidad;
    private Instant occurredAt;
}