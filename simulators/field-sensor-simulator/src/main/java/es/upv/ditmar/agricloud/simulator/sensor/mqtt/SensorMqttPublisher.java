package es.upv.ditmar.agricloud.simulator.sensor.mqtt;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import es.upv.ditmar.agricloud.simulator.sensor.model.SensorReading;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.integration.mqtt.support.MqttHeaders;
import org.springframework.integration.support.MessageBuilder;
import org.springframework.messaging.MessageChannel;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class SensorMqttPublisher {

    private final MessageChannel mqttOutputChannel;
    private final ObjectMapper objectMapper;

    public void publish(String topic, SensorReading reading) {
        try {
            String payload = objectMapper.writeValueAsString(reading);
            mqttOutputChannel.send(
                    MessageBuilder.withPayload(payload)
                            .setHeader(MqttHeaders.TOPIC, topic)
                            .setHeader(MqttHeaders.QOS, 1)
                            .build()
            );
            log.debug("Publicado → {} valor={} unidad={}",
                    topic, reading.getValor(), reading.getUnidad());
        } catch (JsonProcessingException e) {
            log.error("Error serializando SensorReading: {}", e.getMessage());
        }
    }
}