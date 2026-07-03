package es.upv.ditmar.agricloud.edge.sync.sync;

import es.upv.ditmar.agricloud.edge.sync.connectivity.ConnectivityState;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class HourlySyncScheduler {

    private final SyncOrchestrator syncOrchestrator;
    private final ConnectivityState connectivityState;

    @Scheduled(cron = "${sync.hourly-cron}")
    public void syncHorario() {
        if (!connectivityState.isOnline()) {
            log.info("Sync horario omitido — offline");
            return;
        }
        log.info("Iniciando sync horario...");
        int enviados = syncOrchestrator.syncAgregadosHorarios();
        log.info("Sync horario completado — enviados={}", enviados);
    }
}