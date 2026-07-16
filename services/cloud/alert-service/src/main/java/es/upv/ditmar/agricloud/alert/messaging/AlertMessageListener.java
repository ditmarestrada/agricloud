package es.upv.ditmar.agricloud.alert.messaging;

import es.upv.ditmar.agricloud.alert.model.AlertType;
import es.upv.ditmar.agricloud.alert.model.Severidad;
import es.upv.ditmar.agricloud.alert.model.TipoSensor;
import es.upv.ditmar.agricloud.alert.service.AlertService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class AlertMessageListener {
    
    private final AlertService alertService;

    @RabbitListener(queues = "${rabbitmq.queues.alert}")
    public void onMessage(TelemetryIntegrationEvent event) {
        log.debug("Evento recibido device={} tipo={} valor={}",
                event.getDeviceId(), event.getTipoSensor(), event.getValor());

        TipoSensor tipoSensor = mapTipoSensor(event.getTipoSensor());
        if (tipoSensor == null) {
            log.warn("TipoSensor no reconocido: {}", event.getTipoSensor());
            return;
        }

        alertService.create(
                event.getId(),
                event.getTenantId(),
                event.getFincaId(),
                event.getParcelaId(),
                event.getDeviceId(),
                mapTipoSensor(event.getTipoSensor()),
                AlertType.valueOf(event.getTipoAlerta()),
                Severidad.valueOf(event.getSeveridad()),
                event.getValor(),
                event.getUnidad(),
                event.getConfianza(),
                event.getAccionTomada(),
                event.getDuracionMinutos(),
                event.getDecision(),
                event.getOccurredAt()
        );
    }

    private TipoSensor mapTipoSensor(String tipo) {
        return switch (tipo) {
            case "HUMEDAD_SUELO" -> TipoSensor.HUMEDAD_SUELO;
            case "TEMPERATURA"   -> TipoSensor.TEMPERATURA;
            case "HUMEDAD_AIRE"  -> TipoSensor.HUMEDAD_AIRE;
            case "LLUVIA"        -> TipoSensor.LLUVIA;
            default              -> null;
        };
    }
}