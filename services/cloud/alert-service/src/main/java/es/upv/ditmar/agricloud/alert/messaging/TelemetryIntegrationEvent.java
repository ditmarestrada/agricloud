package es.upv.ditmar.agricloud.alert.messaging;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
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