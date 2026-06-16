package es.upv.ditmar.agricloud.aimodel.mqtt;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.integration.mqtt.support.MqttHeaders;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Map;

@Slf4j
@Component
@RequiredArgsConstructor
public class OtaMqttPublisher {

    private final MessageChannel mqttOutputChannel;
    private final ObjectMapper objectMapper;

    @Value("${models.download-base-url:http://api-gateway:8080}")
    private String downloadBaseUrl;

    public boolean publish(String tenantId, String modelId, String version, String checksum) {
        try {
            String topic = "cloud/" + tenantId + "/model/update";

            Map<String, Object> payload = Map.of(
                    "modelId", modelId,
                    "version", version,
                    "downloadUrl", downloadBaseUrl + "/api/models/" + modelId + "/download",
                    "checksum", checksum,
                    "timestamp", Instant.now().toString()
            );

            String payloadJson = objectMapper.writeValueAsString(payload);

            mqttOutputChannel.send(
                    MessageBuilder.withPayload(payloadJson)
                            .setHeader(MqttHeaders.TOPIC, topic)
                            .setHeader(MqttHeaders.QOS, 1)
                            .build()
            );

            log.info("OTA notificación publicada. Tenant: {} Version: {}", tenantId, version);
            return true;

        } catch (Exception e) {
            log.error("Error publicando OTA. Tenant: {} Version: {}", tenantId, version, e);
            return false;
        }
    }
}