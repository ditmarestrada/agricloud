package es.upv.ditmar.agricloud.telemetry.infrastructure.messaging.outbound;

import es.upv.ditmar.agricloud.telemetry.domain.event.TelemetryIntegrationEvent;
import es.upv.ditmar.agricloud.telemetry.domain.model.LecturaAlert;
import org.springframework.stereotype.Component;

import java.time.Instant;

@Component
public class TelemetryIntegrationEventMapper {

    public TelemetryIntegrationEvent toIntegrationEvent(LecturaAlert lectura) {
        return TelemetryIntegrationEvent.builder()
                .tenantId(lectura.getTenantId())
                .deviceId(lectura.getDeviceId())
                .parcelaId(lectura.getParcelaId())
                .fincaId(lectura.getFincaId())
                .tipoSensor(lectura.getTipoSensor().name())
                .valor(lectura.getValor())
                .unidad(lectura.getUnidad())
                .confianza(lectura.getConfianza())
                .accionTomada(lectura.getAccionTomada())
                .occurredAt(lectura.getOccurredAt())
                .build();
    }
}
