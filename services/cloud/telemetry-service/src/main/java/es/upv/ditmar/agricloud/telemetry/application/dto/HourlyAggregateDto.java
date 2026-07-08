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
public class HourlyAggregateDto {
    private String id;
    private String tenantId;
    private String fincaId;
    private String parcelaId;
    private String tipoSensor;
    private String unidad;
    private Instant periodStart;
    private Double valorMedio;
    private Double valorMinimo;
    private Double valorMaximo;
    private Integer numLecturas;
    private Instant receivedAt;
}