package es.upv.ditmar.agricloud.telemetry.application.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LatestHourlyDto {
    private String parcelaId;
    private String tipoSensor;
    private String unidad;
    private Double valorMedio;
    private Double valorMinimo;
    private Double valorMaximo;
    private Instant periodStart;
    private Instant receivedAt;
}