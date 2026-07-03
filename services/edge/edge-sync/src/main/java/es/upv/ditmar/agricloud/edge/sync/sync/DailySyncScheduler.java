package es.upv.ditmar.agricloud.edge.sync.sync;

import es.upv.ditmar.agricloud.edge.sync.connectivity.ConnectivityState;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class DailySyncScheduler {

    private final SyncOrchestrator syncOrchestrator;
    private final ConnectivityState connectivityState;

    @Scheduled(cron = "${sync.daily-cron}")
    public void syncDiario() {
        if (!connectivityState.isOnline()) {
            log.info("Sync diario omitido — offline");
            return;
        }
        log.info("Iniciando sync diario...");
        int enviados = syncOrchestrator.syncResumenesDiarios();
        log.info("Sync diario completado — enviados={}", enviados);
    }
}