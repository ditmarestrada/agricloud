package es.upv.ditmar.agricloud.telemetry.application.dto;

import es.upv.ditmar.agricloud.telemetry.domain.model.TipoSensor;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AlertDto {
    private String id;
    private String tenantId;
    private String fincaId;
    private String parcelaId;
    private String deviceId;
    private TipoSensor tipoSensor;
    private Double valor;
    private String unidad;
    private Double confianza;
    private String accionTomada;
    private Instant occurredAt;
    private Instant receivedAt;
}