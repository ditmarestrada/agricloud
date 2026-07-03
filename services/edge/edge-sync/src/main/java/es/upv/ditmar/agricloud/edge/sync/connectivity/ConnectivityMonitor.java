package es.upv.ditmar.agricloud.edge.sync.connectivity;

import es.upv.ditmar.agricloud.edge.sync.service.SyncLogService;
import es.upv.ditmar.agricloud.edge.sync.sync.SyncOrchestrator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.eclipse.paho.client.mqttv3.IMqttClient;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.integration.mqtt.core.MqttPahoClientFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class ConnectivityMonitor {

    private final MqttPahoClientFactory mqttCloudClientFactory;
    private final ConnectivityState connectivityState;
    private final SyncOrchestrator syncOrchestrator;
    private final SyncLogService syncLogService;

    @Scheduled(fixedDelayString = "${connectivity.check-interval-ms:30000}")
    public void checkConnectivity() {
        boolean ahora = isCloudConnected();
        boolean anterior = connectivityState.isOnline();

        if (ahora == anterior) return;

        if (ahora) {
            // Reconexión detectada
            Long duracionOffline = connectivityState.getDuracionOfflineMs();
            log.info("Reconexión detectada — duracion offline={}ms", duracionOffline);
            connectivityState.setOnline(true);
            syncLogService.logConectividad("ONLINE", duracionOffline);
            syncOrchestrator.syncPendientes();
        } else {
            // Pérdida de conectividad
            log.warn("Pérdida de conectividad con cloud detectada");
            connectivityState.setOnline(false);
            connectivityState.marcarInicioOffline();
            syncLogService.logConectividad("OFFLINE", null);
        }
    }

    private boolean isCloudConnected() {
        try {
            IMqttClient client = (IMqttClient) mqttCloudClientFactory.getClientInstance(
                    null, null);
            return client != null && client.isConnected();
        } catch (Exception e) {
            return false;
        }
    }
}