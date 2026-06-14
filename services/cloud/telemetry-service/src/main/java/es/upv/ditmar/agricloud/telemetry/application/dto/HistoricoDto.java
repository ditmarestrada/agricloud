package es.upv.ditmar.agricloud.telemetry.application.dto;

import es.upv.ditmar.agricloud.telemetry.domain.model.TipoLectura;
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
public class HistoricoDto {
    private String deviceId;
    private TipoLectura tipo;
    private List<PuntoHistorico> lecturas;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class PuntoHistorico {
        private Double valor;
        private Instant timestamp;
    }
}
