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
    private String id;
    private String tenantId;
    private String fincaId;
    private String parcelaId;
    private String deviceId;
    private String tipoSensor;
    private Double valor;
    private String unidad;
    private String tipoAlerta;
    private String severidad;
    private Double confianza;
    private String accionTomada;
    private Integer duracionMinutos;
    private String decision;
    private Instant occurredAt;
}