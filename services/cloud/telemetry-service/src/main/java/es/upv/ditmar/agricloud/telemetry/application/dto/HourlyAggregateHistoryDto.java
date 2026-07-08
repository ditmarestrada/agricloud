package es.upv.ditmar.agricloud.telemetry.application.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class HourlyAggregateHistoryDto {
    private String parcelaId;
    private String tipoSensor;
    private String unidad;
    private List<HourlyDataPoint> agregados;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class HourlyDataPoint {
        private Instant periodStart;
        private Double valorMedio;
        private Double valorMinimo;
        private Double valorMaximo;
        private Integer numLecturas;
        private String unidad;
    }
}