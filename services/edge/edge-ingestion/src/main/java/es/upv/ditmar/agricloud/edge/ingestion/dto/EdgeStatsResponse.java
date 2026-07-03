package es.upv.ditmar.agricloud.edge.ingestion.dto;

import lombok.Builder;
import lombok.Data;

import java.time.Instant;
import java.util.Map;

@Data
@Builder
public class EdgeStatsResponse {
    private Long totalLecturas;
    private Long pendientesSincronizacion;
    private Instant ultimaLectura;
    private Map<String, Long> lecturasPorTipo;
}