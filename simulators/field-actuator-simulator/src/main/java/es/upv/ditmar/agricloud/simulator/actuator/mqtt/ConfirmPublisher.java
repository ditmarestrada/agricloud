package es.upv.ditmar.agricloud.simulator.actuator.mqtt;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import es.upv.ditmar.agricloud.simulator.actuator.model.ActuatorState;
import es.upv.ditmar.agricloud.simulator.actuator.model.IrrigationConfirmation;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.integration.mqtt.support.MqttHeaders;
import org.springframework.integration.support.MessageBuilder;
import org.springframework.messaging.MessageChannel;
import org.springframework.stereotype.Component;

import java.time.Instant;

@Slf4j
@Component
@RequiredArgsConstructor
public class ConfirmPublisher {

    private final MessageChannel mqttActuatorOutputChannel;
    private final ObjectMapper objectMapper;

    @Value("${simulator.tenant-id}")
    private String tenantId;

    @Value("${simulator.finca-id}")
    private String fincaId;

    @Value("${simulator.parcela-id}")
    private String parcelaId;

    @Value("${simulator.device-id}")
    private String deviceId;

    public void publish(IrrigationConfirmation confirmation) {
        String topic = String.format("field/%s/%s/%s/actuator/%s/confirm",
                tenantId, fincaId, parcelaId, deviceId);
        publishToTopic(topic, confirmation);
    }

    public void publishStatus(ActuatorState estado) {
        String topic = String.format("field/%s/%s/%s/actuator/%s/status",
                tenantId, fincaId, parcelaId, deviceId);

        IrrigationConfirmation status = IrrigationConfirmation.builder()
                .deviceId(deviceId)
                .estadoActual(estado)
                .resultado("STATUS")
                .occurredAt(Instant.now())
                .build();

        publishToTopic(topic, status);
    }

    private void publishToTopic(String topic, Object payload) {
        try {
            String json = objectMapper.writeValueAsString(payload);
            mqttActuatorOutputChannel.send(
                    MessageBuilder.withPayload(json)
                            .setHeader(MqttHeaders.TOPIC, topic)
                            .setHeader(MqttHeaders.QOS, 1)
                            .build()
            );
            log.debug("Confirmación publicada → {}", topic);
        } catch (JsonProcessingException e) {
            log.error("Error serializando confirmación: {}", e.getMessage());
        }
    }
}