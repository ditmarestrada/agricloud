package es.upv.ditmar.agricloud.edge.ai.mqtt;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.integration.mqtt.support.MqttHeaders;
import org.springframework.integration.support.MessageBuilder;
import org.springframework.messaging.MessageChannel;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Map;

@Slf4j
@Component
@RequiredArgsConstructor
public class ActuatorCommandPublisher {

    private final MessageChannel mqttAiOutputChannel;
    private final ObjectMapper objectMapper;

    public void publish(String tenantId, String fincaId, String parcelaId,
                        String deviceId, String accion, int duracionMinutos,
                        Instant occurredAt) {

        String topic = "field/" + tenantId + "/" + fincaId + "/"
                + parcelaId + "/actuator/" + deviceId + "/command";

        try {
            String payload = objectMapper.writeValueAsString(Map.of(
                    "accion", accion,
                    "duracionMinutos", duracionMinutos,
                    "occurredAt", occurredAt.toString()
            ));

            mqttAiOutputChannel.send(
                    MessageBuilder.withPayload(payload)
                            .setHeader(MqttHeaders.TOPIC, topic)
                            .setHeader(MqttHeaders.QOS, 1)
                            .build()
            );
            log.info("Comando actuador publicado → {} accion={} duracion={}min",
                    topic, accion, duracionMinutos);

        } catch (JsonProcessingException e) {
            log.error("Error serializando comando actuador: {}", e.getMessage());
        }
    }
}