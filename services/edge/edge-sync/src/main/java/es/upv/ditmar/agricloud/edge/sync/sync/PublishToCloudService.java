package es.upv.ditmar.agricloud.edge.sync.sync;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import es.upv.ditmar.agricloud.edge.sync.exception.CloudPublishException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.integration.mqtt.support.MqttHeaders;
import org.springframework.integration.support.MessageBuilder;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.MessagingException;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class PublishToCloudService {

    private final MessageChannel mqttCloudOutputChannel;
    private final ObjectMapper objectMapper;

    @Value("${mqtt.topics.cloud.alert-output}")
    private String alertOutputTopic;

    @Value("${mqtt.topics.cloud.hourly-output}")
    private String hourlyOutputTopic;

    @Value("${mqtt.topics.cloud.daily-output}")
    private String dailyOutputTopic;

    public void publishAlert(String tenantId, Object payload) {
        String topic = alertOutputTopic.replace("{tenantId}", tenantId);
        publish(topic, payload);
        log.info("Alerta publicada en cloud → {}", topic);
    }

    public void publishHourly(String tenantId, Object payload) {
        String topic = hourlyOutputTopic.replace("{tenantId}", tenantId);
        publish(topic, payload);
        log.info("Agregado horario publicado en cloud → {}", topic);
    }

    public void publishDaily(String tenantId, Object payload) {
        String topic = dailyOutputTopic.replace("{tenantId}", tenantId);
        publish(topic, payload);
        log.info("Resumen diario publicado en cloud → {}", topic);
    }
    
    private void publish(String topic, Object payload) {
        String json;
        try {
            json = objectMapper.writeValueAsString(payload);
        } catch (JsonProcessingException e) {
            log.error("Error serializando payload para topic={}: {}", topic, e.getMessage());
            throw new RuntimeException("Error publicando en cloud", e);
        }

        try {
            mqttCloudOutputChannel.send(
                    MessageBuilder.withPayload(json)
                            .setHeader(MqttHeaders.TOPIC, topic)
                            .setHeader(MqttHeaders.QOS, 1)
                            .build()
            );
        } catch (MessagingException e) {
            log.error("No se pudo publicar en cloud (posible pérdida de conexión) topic={}: {}",
                    topic, e.getMessage());
            throw new CloudPublishException("No se pudo enviar a cloud: " + topic, e);
        }
    }
}