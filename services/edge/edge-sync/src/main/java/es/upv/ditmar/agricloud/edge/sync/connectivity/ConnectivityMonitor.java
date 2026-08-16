package es.upv.ditmar.agricloud.edge.sync.connectivity;

import es.upv.ditmar.agricloud.edge.sync.service.SyncLogService;
import es.upv.ditmar.agricloud.edge.sync.sync.SyncOrchestrator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.integration.mqtt.event.MqttConnectionFailedEvent;
import org.springframework.integration.mqtt.event.MqttSubscribedEvent;
import org.springframework.integration.mqtt.inbound.MqttPahoMessageDrivenChannelAdapter;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class ConnectivityMonitor {

    private final MqttPahoMessageDrivenChannelAdapter mqttCloudInboundAdapter;
    private final ConnectivityState connectivityState;
    private final SyncOrchestrator syncOrchestrator;
    private final SyncLogService syncLogService;

    @EventListener
    public void onSubscribed(MqttSubscribedEvent event) {
        if (event.getSource() != mqttCloudInboundAdapter) return;
        marcarOnline();
    }

    @EventListener
    public void onConnectionFailed(MqttConnectionFailedEvent event) {
        if (event.getSource() != mqttCloudInboundAdapter) return;
        marcarOffline(event.getCause());
    }

    private synchronized void marcarOnline() {
        if (connectivityState.isOnline()) return;
        Long duracionOffline = connectivityState.getDuracionOfflineMs();
        log.info("Reconexión detectada — duracion offline={}ms", duracionOffline);
        connectivityState.setOnline(true);
        syncLogService.logConectividad("ONLINE", duracionOffline);
        syncOrchestrator.syncPendientes();
    }

    private synchronized void marcarOffline(Throwable cause) {
        if (!connectivityState.isOnline()) return;
        log.warn("Pérdida de conectividad con cloud detectada: {}",
                cause != null ? cause.getMessage() : "desconocida");
        connectivityState.setOnline(false);
        connectivityState.marcarInicioOffline();
        syncLogService.logConectividad("OFFLINE", null);
    }
}