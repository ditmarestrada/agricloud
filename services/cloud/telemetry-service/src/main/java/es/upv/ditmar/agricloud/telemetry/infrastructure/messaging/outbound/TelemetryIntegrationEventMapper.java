package es.upv.ditmar.agricloud.telemetry.infrastructure.messaging.outbound;

import es.upv.ditmar.agricloud.telemetry.domain.event.TelemetryIntegrationEvent;
import es.upv.ditmar.agricloud.telemetry.domain.model.LecturaSensor;
import org.springframework.stereotype.Component;

@Component
public class TelemetryIntegrationEventMapper {

    public TelemetryIntegrationEvent toIntegrationEvent(LecturaSensor lectura) {
        return TelemetryIntegrationEvent.builder()
                .tenantId(lectura.getTenantId())
                .deviceId(lectura.getDeviceId())
                .parcelaId(lectura.getParcelaId())
                .fincaId(lectura.getFincaId())
                .tipo(lectura.getTipo().name())
                .agregado(lectura.getAgregado().name())
                .valor(lectura.getValor())
                .unidad(lectura.getUnidad())
                .timestamp(lectura.getTimestamp())
                .build();
    }
}
