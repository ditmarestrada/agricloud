package es.upv.ditmar.agricloud.telemetry.infrastructure.messaging.outbound;

import es.upv.ditmar.agricloud.telemetry.domain.event.TelemetryIntegrationEvent;
import es.upv.ditmar.agricloud.telemetry.domain.model.LecturaEdgeAlert;
import org.springframework.stereotype.Component;

@Component
public class TelemetryIntegrationEventMapper {

    public TelemetryIntegrationEvent toIntegrationEvent(LecturaEdgeAlert lectura) {
        return TelemetryIntegrationEvent.builder()
                .id(lectura.getId())
                .tenantId(lectura.getTenantId())
                .fincaId(lectura.getFincaId())
                .parcelaId(lectura.getParcelaId())
                .deviceId(lectura.getDeviceId())
                .tipoSensor(lectura.getTipoSensor().name())
                .valor(lectura.getValor())
                .unidad(lectura.getUnidad())
                .tipoAlerta(lectura.getTipoAlerta())
                .severidad(lectura.getSeveridad())
                .confianza(lectura.getConfianza())
                .accionTomada(lectura.getAccionTomada())
                .duracionMinutos(lectura.getDuracionMinutos())
                .decision(lectura.getDecision())
                .occurredAt(lectura.getOccurredAt())
                .build();
    }
}
