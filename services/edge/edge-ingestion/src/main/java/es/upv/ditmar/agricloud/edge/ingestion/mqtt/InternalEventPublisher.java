package es.upv.ditmar.agricloud.edge.ingestion.mqtt;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import es.upv.ditmar.agricloud.edge.ingestion.dto.InternalReadingEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.integration.mqtt.support.MqttHeaders;
import org.springframework.integration.support.MessageBuilder;
import org.springframework.messaging.MessageChannel;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class InternalEventPublisher {

    private final MessageChannel mqttOutputChannel;
    private final ObjectMapper objectMapper;

    @Value("${mqtt.topics.internal-output}")
    private String internalOutputBaseTopic;

    public void publish(InternalReadingEvent event) {
        String topic = internalOutputBaseTopic + "/"
                + event.getTenantId() + "/"
                + event.getFincaId() + "/"
                + event.getParcelaId() + "/reading/new";

        try {
            String payload = objectMapper.writeValueAsString(event);
            mqttOutputChannel.send(
                    MessageBuilder.withPayload(payload)
                            .setHeader(MqttHeaders.TOPIC, topic)
                            .setHeader(MqttHeaders.QOS, 1)
                            .build()
            );
            log.debug("Evento interno publicado → {} valor={}", topic, event.getValor());
        } catch (JsonProcessingException e) {
            log.error("Error serializando InternalReadingEvent: {}", e.getMessage());
        }
    }
}