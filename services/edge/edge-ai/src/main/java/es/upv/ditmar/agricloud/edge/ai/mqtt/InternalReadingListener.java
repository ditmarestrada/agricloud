package es.upv.ditmar.agricloud.edge.ai.mqtt;

import com.fasterxml.jackson.databind.ObjectMapper;
import es.upv.ditmar.agricloud.edge.ai.accumulator.ParcelaAccumulator;
import es.upv.ditmar.agricloud.edge.ai.dto.InternalReadingEvent;
import es.upv.ditmar.agricloud.edge.ai.inference.IrrigationDecisionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.integration.annotation.ServiceActivator;
import org.springframework.messaging.Message;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class InternalReadingListener {

    private final IrrigationDecisionService irrigationDecisionService;
    private final ParcelaAccumulator parcelaAccumulator;
    private final ObjectMapper objectMapper;

    @ServiceActivator(inputChannel = "mqttAiInputChannel")
    public void onMessage(Message<String> message) {
        String topic = (String) message.getHeaders().get("mqtt_receivedTopic");
        String payload = message.getPayload();

        log.debug("Evento interno recibido tópico={}", topic);

        // Filtrar solo tópicos de reading/new
        if (topic == null || !topic.contains("/reading/new")) {
            log.debug("Tópico ignorado — no es reading/new: {}", topic);
            return;
        }

        try {
            InternalReadingEvent event = objectMapper.readValue(payload, InternalReadingEvent.class);

            // 1. Acumular en memoria para agregados horarios
            parcelaAccumulator.add(
                    event.getTenantId(),
                    event.getFincaId(),
                    event.getParcelaId(),
                    event.getTipoSensor(),
                    event.getValor(),
                    event.getUnidad());

            // 2. Ejecutar inferencia y tomar decisión
            irrigationDecisionService.process(event);

        } catch (Exception e) {
            log.error("Error procesando evento interno tópico={}: {}", topic, e.getMessage());
        }
    }
}