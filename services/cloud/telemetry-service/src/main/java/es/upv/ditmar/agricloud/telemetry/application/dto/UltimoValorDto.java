package es.upv.ditmar.agricloud.telemetry.application.dto;

import es.upv.ditmar.agricloud.telemetry.domain.model.TipoLectura;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UltimoValorDto {
    private String deviceId;
    private TipoLectura tipo;
    private Double valor;
    private String unidad;
    private Instant timestamp;
    private Instant receivedAt;
}
