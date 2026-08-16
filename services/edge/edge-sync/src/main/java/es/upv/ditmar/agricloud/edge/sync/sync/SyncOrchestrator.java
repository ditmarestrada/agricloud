package es.upv.ditmar.agricloud.edge.sync.sync;

import es.upv.ditmar.agricloud.edge.sync.model.*;
import es.upv.ditmar.agricloud.edge.sync.service.DailySummaryService;
import es.upv.ditmar.agricloud.edge.sync.service.EdgeAlertService;
import es.upv.ditmar.agricloud.edge.sync.service.HourlyAggregateService;
import es.upv.ditmar.agricloud.edge.sync.service.SyncLogService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class SyncOrchestrator {

    private final EdgeAlertService edgeAlertService;
    private final HourlyAggregateService hourlyAggregateService;
    private final DailySummaryService dailySummaryService;
    private final PublishToCloudService publishToCloudService;
    private final SyncLogService syncLogService;

    @Transactional
    public int syncAlertas() {
        List<EdgeAlert> pendientes = edgeAlertService
                .findBySyncEstadoOrderByOccurredAtAsc(SyncEstado.PENDIENTE);

        if (pendientes.isEmpty()) return 0;

        SyncLog syncLog = syncLogService.iniciar(TipoSync.ALERT,
                "Sincronizando " + pendientes.size() + " alertas pendientes");

        try {
            for (EdgeAlert alert : pendientes) {
                publishToCloudService.publishAlert(alert.getTenantId(), alert);
            }
            List<String> ids = pendientes.stream().map(EdgeAlert::getId).toList();
            edgeAlertService.markAsSynced(ids);
            syncLogService.completar(syncLog, pendientes.size());
            log.info("Alertas sincronizadas: {}", pendientes.size());
            return pendientes.size();
        } catch (Exception e) {
            syncLogService.fallar(syncLog, e.getMessage());
            log.error("Error sincronizando alertas: {}", e.getMessage());
            return 0;
        }
    }

    @Transactional
    public int syncAgregadosHorarios() {
        List<HourlyAggregate> pendientes = hourlyAggregateService
                .findBySyncEstadoOrderByPeriodStartAsc(SyncEstado.PENDIENTE);

        if (pendientes.isEmpty()) return 0;

        SyncLog syncLog = syncLogService.iniciar(TipoSync.HOURLY,
                "Sincronizando " + pendientes.size() + " agregados horarios");

        try {
            for (HourlyAggregate aggregate : pendientes) {
                publishToCloudService.publishHourly(aggregate.getTenantId(), aggregate);
            }
            List<String> ids = pendientes.stream().map(HourlyAggregate::getId).toList();
            hourlyAggregateService.markAsSynced(ids);
            syncLogService.completar(syncLog, pendientes.size());
            log.info("Agregados horarios sincronizados: {}", pendientes.size());
            return pendientes.size();
        } catch (Exception e) {
            syncLogService.fallar(syncLog, e.getMessage());
            log.error("Error sincronizando agregados horarios: {}", e.getMessage());
            return 0;
        }
    }

    @Transactional
    public int syncResumenesDiarios() {
        List<DailySummary> pendientes = dailySummaryService
                .findBySyncEstadoOrderByDayStartAsc(SyncEstado.PENDIENTE);

        if (pendientes.isEmpty()) return 0;

        SyncLog syncLog = syncLogService.iniciar(TipoSync.DAILY,
                "Sincronizando " + pendientes.size() + " resúmenes diarios");

        try {
            for (DailySummary summary : pendientes) {
                publishToCloudService.publishDaily(summary.getTenantId(), summary);
            }
            List<String> ids = pendientes.stream().map(DailySummary::getId).toList();
            dailySummaryService.markAsSynced(ids);
            syncLogService.completar(syncLog, pendientes.size());
            log.info("Resúmenes diarios sincronizados: {}", pendientes.size());
            return pendientes.size();
        } catch (Exception e) {
            syncLogService.fallar(syncLog, e.getMessage());
            log.error("Error sincronizando resúmenes diarios: {}", e.getMessage());
            return 0;
        }
    }
    
    @Transactional
    public void syncPendientes() {
        log.info("Sincronizando todos los pendientes tras reconexión...");
        int alertas  = syncAlertas();
        int horarios = syncAgregadosHorarios();
        int diarios  = syncResumenesDiarios();
        log.info("Sync completo — alertas={} horarios={} diarios={}", alertas, horarios, diarios);
    }
}