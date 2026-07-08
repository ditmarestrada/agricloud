package es.upv.ditmar.agricloud.simulator.actuator.mqtt;

import com.fasterxml.jackson.databind.ObjectMapper;
import es.upv.ditmar.agricloud.simulator.actuator.model.IrrigationCommand;
import es.upv.ditmar.agricloud.simulator.actuator.service.ActuatorService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.integration.annotation.ServiceActivator;
import org.springframework.messaging.Message;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class CommandSubscriber {

    private final ActuatorService actuatorService;
    private final ObjectMapper objectMapper;

    @ServiceActivator(inputChannel = "mqttActuatorInputChannel")
    public void onCommand(Message<String> message) {
        String topic = (String) message.getHeaders().get("mqtt_receivedTopic");
        String payload = message.getPayload();

        log.debug("Comando recibido tópico={}", topic);

        try {
            IrrigationCommand comando = objectMapper.readValue(payload, IrrigationCommand.class);
            actuatorService.ejecutar(comando);
        } catch (Exception e) {
            log.error("Error procesando comando tópico={}: {}", topic, e.getMessage());
        }
    }
}