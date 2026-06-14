package es.upv.ditmar.agricloud.telemetry.adapter.api.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class UltimoValorResponse {
    private String deviceId;
    private String tipo;
    private Double valor;
    private String unidad;
    private Instant timestamp;
    private Instant receivedAt;
}
