package es.upv.ditmar.agricloud.telemetry.adapter.mqtt;

import es.upv.ditmar.agricloud.telemetry.application.command.CommandBus;
import es.upv.ditmar.agricloud.telemetry.application.command.ingest.IngestLecturaCommand;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.integration.annotation.ServiceActivator;
import org.springframework.integration.mqtt.support.MqttHeaders;
import org.springframework.messaging.Message;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class MqttMessageListener {

    private final CommandBus commandBus;
    private final MqttPayloadParser payloadParser;

    @ServiceActivator(inputChannel = "mqttInputChannel")
    public void handleMessage(Message<String> message) {
        String topic = message.getHeaders().get(MqttHeaders.RECEIVED_TOPIC, String.class);
        String payload = message.getPayload();

        log.debug("Mensaje MQTT recibido. Topic: {}", topic);

        try {
            IngestLecturaCommand command = payloadParser.parse(topic, payload);
            commandBus.dispatch(command);
        } catch (Exception e) {
            log.error("Error procesando mensaje MQTT. Topic: {}", topic, e);
        }
    }
}
