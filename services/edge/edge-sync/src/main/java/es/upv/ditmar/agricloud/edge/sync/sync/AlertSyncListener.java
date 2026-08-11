package es.upv.ditmar.agricloud.edge.sync.sync;

import com.fasterxml.jackson.databind.ObjectMapper;
import es.upv.ditmar.agricloud.edge.sync.exception.CloudPublishException;
import es.upv.ditmar.agricloud.edge.sync.model.SyncLog;
import es.upv.ditmar.agricloud.edge.sync.model.TipoSync;
import es.upv.ditmar.agricloud.edge.sync.service.AlertSyncService;
import es.upv.ditmar.agricloud.edge.sync.service.SyncLogService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.integration.annotation.ServiceActivator;
import org.springframework.messaging.Message;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

@Slf4j
@Component
@RequiredArgsConstructor
public class AlertSyncListener {

    private final PublishToCloudService publishToCloudService;
    private final AlertSyncService alertSyncService;
    private final SyncLogService syncLogService;
    private final ObjectMapper objectMapper;

    @ServiceActivator(inputChannel = "mqttLocalInputChannel")
    public void onMessage(Message<String> message) {
        String topic = (String) message.getHeaders().get("mqtt_receivedTopic");
        String payload = message.getPayload();

        log.debug("Alerta crítica recibida de Mosquitto tópico={}", topic);

        Map<?, ?> alertMap = null;
        String alertId = null;
        SyncLog syncLog = null;
        
        try {
            alertMap = objectMapper.readValue(payload, Map.class);
            String tenantId = (String) alertMap.get("tenantId");
            alertId  = (String) alertMap.get("id");

            syncLog = syncLogService.iniciar(TipoSync.ALERT,
                    "Alerta tiempo real tópico=" + topic);

            publishToCloudService.publishAlert(tenantId, alertMap);

            // Marcar como sincronizada para evitar duplicado en SyncOrchestrator
            if (alertId != null) {
                alertSyncService.markAsSynced(List.of(alertId));
            } else {
                log.warn("Alerta sin id — no se puede marcar como sincronizada");
            }

            syncLogService.completar(syncLog, 1);
            log.info("Alerta reenviada a cloud y marcada sincronizada — tenantId={} alertId={}",
                    tenantId, alertId);

        } catch (CloudPublishException e) {
            log.error("Alerta NO sincronizada — sin conexión a cloud. tópico={} alertId={}",
                    topic, alertMap != null ? alertMap.get("id") : null);
            if (syncLog != null) {
                syncLogService.fallar(syncLog, e.getMessage());
            }
        } catch (Exception e) {
            log.error("Error procesando alerta crítica tópico={}: {}", topic, e.getMessage());
            if (syncLog != null) {
                syncLogService.fallar(syncLog, e.getMessage());
            }
        }
    }
}