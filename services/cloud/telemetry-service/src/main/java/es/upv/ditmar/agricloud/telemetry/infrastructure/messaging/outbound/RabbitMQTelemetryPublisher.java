package es.upv.ditmar.agricloud.telemetry.infrastructure.messaging.outbound;

import es.upv.ditmar.agricloud.telemetry.domain.event.LecturaRecibidaEvent;
import es.upv.ditmar.agricloud.telemetry.domain.event.TelemetryIntegrationEvent;
import es.upv.ditmar.agricloud.telemetry.domain.model.TipoAgregado;
import es.upv.ditmar.agricloud.telemetry.domain.port.TelemetryEventPublisher;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class RabbitMQTelemetryPublisher implements TelemetryEventPublisher {

    private final RabbitTemplate rabbitTemplate;
    private final TelemetryIntegrationEventMapper mapper;

    @Value("${rabbitmq.exchange}")
    private String exchange;

    @Value("${rabbitmq.routing-key.alert}")
    private String routingKeyAlert;

    @Value("${rabbitmq.routing-key.hourly}")
    private String routingKeyHourly;

    @Value("${rabbitmq.routing-key.daily}")
    private String routingKeyDaily;

    @EventListener
    public void on(LecturaRecibidaEvent event) {
        TelemetryIntegrationEvent integrationEvent = mapper.toIntegrationEvent(event.getLectura());
        String routingKey = resolveRoutingKey(event.getLectura().getAgregado());
        log.debug("Publicando a RabbitMQ. RoutingKey: {}", routingKey);
        rabbitTemplate.convertAndSend(exchange, routingKey, integrationEvent);
    }

    private String resolveRoutingKey(TipoAgregado agregado) {
        return switch (agregado) {
            case ALERT  -> routingKeyAlert;
            case HOURLY -> routingKeyHourly;
            case DAILY  -> routingKeyDaily;
        };
    }
}
