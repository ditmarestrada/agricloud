package es.upv.ditmar.agricloud.edge.ai.mqtt;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import es.upv.ditmar.agricloud.edge.ai.dto.EdgeAlertEvent;
import es.upv.ditmar.agricloud.edge.ai.dto.InternalReadingEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.integration.mqtt.support.MqttHeaders;
import org.springframework.integration.support.MessageBuilder;
import org.springframework.messaging.MessageChannel;
import org.springframework.stereotype.Component;

import java.util.Map;

@Slf4j
@Component
@RequiredArgsConstructor
public class AlertPublisher {

    private final MessageChannel mqttAiOutputChannel;
    private final ObjectMapper objectMapper;

    public void publish(EdgeAlertEvent event) {
        String topic = "edge/internal/" + event.getTenantId() + "/"
                + event.getParcelaId() + "/alert/critical";

        try {
            String payload = objectMapper.writeValueAsString(Map.ofEntries(
                    Map.entry("id", event.getId()),
                    Map.entry("tenantId", event.getTenantId()),
                    Map.entry("fincaId", event.getFincaId()),
                    Map.entry("parcelaId", event.getParcelaId()),
                    Map.entry("deviceId", event.getDeviceId()),
                    Map.entry("tipoSensor", event.getTipoSensor().name()),
                    Map.entry("valor", event.getValor()),
                    Map.entry("unidad", event.getUnidad()),
                    Map.entry("tipoAlerta", event.getTipoAlerta()),
                    Map.entry("severidad", event.getSeveridad()),
                    Map.entry("confianza", event.getConfianza()),
                    Map.entry("accionTomada", event.getAccionTomada()),
                    Map.entry("duracionMinutos", event.getDuracionMinutos()),
                    Map.entry("decision", event.getDecision()),
                    Map.entry("occurredAt", event.getOccurredAt().toString())
            ));

            mqttAiOutputChannel.send(
                    MessageBuilder.withPayload(payload)
                            .setHeader(MqttHeaders.TOPIC, topic)
                            .setHeader(MqttHeaders.QOS, 1)
                            .build()
            );
            log.warn("Alerta crítica publicada → {} alertId={}", topic, event.getId());

        } catch (JsonProcessingException e) {
            log.error("Error serializando alerta crítica: {}", e.getMessage());
        }
    }
}