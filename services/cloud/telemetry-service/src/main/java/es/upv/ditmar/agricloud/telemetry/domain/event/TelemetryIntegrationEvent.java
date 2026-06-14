package es.upv.ditmar.agricloud.telemetry.domain.event;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TelemetryIntegrationEvent {
    private String tenantId;
    private String deviceId;
    private String parcelaId;
    private String fincaId;
    private String tipo;
    private String agregado;
    private Double valor;
    private String unidad;
    private Instant timestamp;
}
