package es.upv.ditmar.agricloud.edge.sync.controller;

import es.upv.ditmar.agricloud.edge.sync.connectivity.ConnectivityState;
import es.upv.ditmar.agricloud.edge.sync.dto.ForceSyncResponse;
import es.upv.ditmar.agricloud.edge.sync.dto.SyncStatusResponse;
import es.upv.ditmar.agricloud.edge.sync.model.SyncLogEstado;
import es.upv.ditmar.agricloud.edge.sync.model.TipoSync;
import es.upv.ditmar.agricloud.edge.sync.repository.DailySummaryRepository;
import es.upv.ditmar.agricloud.edge.sync.repository.EdgeAlertRepository;
import es.upv.ditmar.agricloud.edge.sync.repository.HourlyAggregateRepository;
import es.upv.ditmar.agricloud.edge.sync.repository.SyncLogRepository;
import es.upv.ditmar.agricloud.edge.sync.model.SyncEstado;
import es.upv.ditmar.agricloud.edge.sync.service.SyncLogService;
import es.upv.ditmar.agricloud.edge.sync.sync.SyncOrchestrator;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/edge/sync")
@RequiredArgsConstructor
public class EdgeSyncController {

    private final ConnectivityState connectivityState;
    private final SyncOrchestrator syncOrchestrator;
    private final SyncLogService syncLogService;
    private final SyncLogRepository syncLogRepository;
    private final EdgeAlertRepository edgeAlertRepository;
    private final HourlyAggregateRepository hourlyAggregateRepository;
    private final DailySummaryRepository dailySummaryRepository;

    @GetMapping("/status")
    public ResponseEntity<SyncStatusResponse> getStatus() {
        return ResponseEntity.ok(SyncStatusResponse.builder()
                .cloudConectado(connectivityState.isOnline())
                .ultimaSyncAlert(syncLogService.getUltimaSync(TipoSync.ALERT))
                .ultimaSyncHourly(syncLogService.getUltimaSync(TipoSync.HOURLY))
                .ultimaSyncDaily(syncLogService.getUltimaSync(TipoSync.DAILY))
                .pendientesAlert(edgeAlertRepository.countBySyncEstado(SyncEstado.PENDIENTE))
                .pendientesHourly(hourlyAggregateRepository.countBySyncEstado(SyncEstado.PENDIENTE))
                .pendientesDaily(dailySummaryRepository.countBySyncEstado(SyncEstado.PENDIENTE))
                .modeloActivo("v1.0.0")
                .build());
    }

    @PostMapping("/force")
    public ResponseEntity<ForceSyncResponse> forceSync() {
        int alertas  = syncOrchestrator.syncAlertas();
        int horarios = syncOrchestrator.syncAgregadosHorarios();
        int diarios  = syncOrchestrator.syncResumenesDiarios();

        return ResponseEntity.ok(ForceSyncResponse.builder()
                .alertasEnviadas(alertas)
                .agregadosEnviados(horarios)
                .resumenesEnviados(diarios)
                .build());
    }

    @GetMapping("/logs")
    public ResponseEntity<?> getLogs(
            @RequestParam(required = false) es.upv.ditmar.agricloud.edge.sync.model.TipoSync tipo,
            @RequestParam(required = false) SyncLogEstado estado,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {

        return ResponseEntity.ok(
                syncLogRepository.findByFilters(tipo, estado, PageRequest.of(page, size)));
    }
}