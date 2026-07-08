package es.upv.ditmar.agricloud.telemetry.infrastructure.messaging.outbound;

import es.upv.ditmar.agricloud.telemetry.domain.event.LecturaRecibidaEvent;
import es.upv.ditmar.agricloud.telemetry.domain.event.TelemetryIntegrationEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class RabbitMQTelemetryPublisher {

    private final RabbitTemplate rabbitTemplate;
    private final TelemetryIntegrationEventMapper mapper;

    @Value("${rabbitmq.exchange}")
    private String exchange;

    @Value("${rabbitmq.routing-key.alert}")
    private String routingKeyAlert;

    @EventListener
    public void on(LecturaRecibidaEvent event) {
        TelemetryIntegrationEvent integrationEvent = mapper.toIntegrationEvent(event.getLectura());
        
        log.debug("Publicando a RabbitMQ. RoutingKey: {}", routingKeyAlert);
        rabbitTemplate.convertAndSend(exchange, routingKeyAlert, integrationEvent);
    }
}
