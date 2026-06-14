package es.upv.ditmar.agricloud.telemetry.application.dto;

import es.upv.ditmar.agricloud.telemetry.domain.model.TipoAgregado;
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
public class LecturaDto {
    private String id;
    private String tenantId;
    private String deviceId;
    private String parcelaId;
    private String fincaId;
    private TipoLectura tipo;
    private TipoAgregado agregado;
    private Double valor;
    private String unidad;
    private Instant timestamp;
    private Instant receivedAt;
}
