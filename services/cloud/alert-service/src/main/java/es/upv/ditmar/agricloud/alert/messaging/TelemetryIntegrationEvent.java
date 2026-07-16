package es.upv.ditmar.agricloud.alert.messaging;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class TelemetryIntegrationEvent {
    private String id;
    private String tenantId;
    private String deviceId;
    private String parcelaId;
    private String fincaId;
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