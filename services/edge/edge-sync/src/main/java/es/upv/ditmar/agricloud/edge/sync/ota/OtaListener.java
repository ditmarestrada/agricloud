package es.upv.ditmar.agricloud.edge.sync.ota;

import com.fasterxml.jackson.databind.ObjectMapper;
import es.upv.ditmar.agricloud.edge.sync.dto.OtaNotification;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.integration.annotation.ServiceActivator;
import org.springframework.messaging.Message;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class OtaListener {

    private final OtaDownloader otaDownloader;
    private final ModelDeployer modelDeployer;
    private final ObjectMapper objectMapper;

    @ServiceActivator(inputChannel = "mqttCloudInputChannel")
    public void onMessage(Message<String> message) {
        String topic = (String) message.getHeaders().get("mqtt_receivedTopic");
        String payload = message.getPayload();

        log.info("Notificación OTA recibida tópico={}", topic);

        try {
            OtaNotification notification = objectMapper.readValue(payload, OtaNotification.class);
            log.info("OTA — modelId={} version={}", notification.getModelId(), notification.getVersion());

            // 1. Descargar modelo
            String localPath = otaDownloader.download(
                    notification.getDownloadUrl(),
                    notification.getVersion(),
                    notification.getChecksum()
            );

            if (localPath == null) {
                log.error("OTA fallida — descarga o checksum inválido para version={}",
                        notification.getVersion());
                return;
            }

            // 2. Desplegar modelo en Edge AI
            modelDeployer.deploy(localPath, notification.getVersion());

        } catch (Exception e) {
            log.error("Error procesando notificación OTA tópico={}: {}", topic, e.getMessage());
        }
    }
}