package es.upv.ditmar.agricloud.simulator.sensor.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SensorReading {
    private Double valor;
    private String unidad;
    private Instant occurredAt;
}