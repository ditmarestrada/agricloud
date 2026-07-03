package es.upv.ditmar.agricloud.edge.sync.service;

import es.upv.ditmar.agricloud.edge.sync.model.SyncLog;
import es.upv.ditmar.agricloud.edge.sync.model.SyncLogEstado;
import es.upv.ditmar.agricloud.edge.sync.model.TipoSync;
import es.upv.ditmar.agricloud.edge.sync.repository.SyncLogRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Slf4j
@Service
@RequiredArgsConstructor
public class SyncLogService {

    private final SyncLogRepository syncLogRepository;

    @Transactional
    public SyncLog iniciar(TipoSync tipoSync, String detalle) {
        SyncLog syncLog = SyncLog.builder()
                .tipoSync(tipoSync)
                .detalle(detalle)
                .registrosEnviados(0)
                .reintentos(0)
                .build();
        return syncLogRepository.save(syncLog);
    }

    @Transactional
    public void completar(SyncLog syncLog, int registrosEnviados) {
        syncLog.setEstado(SyncLogEstado.COMPLETADO);
        syncLog.setRegistrosEnviados(registrosEnviados);
        syncLog.setFinishedAt(Instant.now());
        syncLogRepository.save(syncLog);
        log.info("SyncLog COMPLETADO tipo={} registros={}", syncLog.getTipoSync(), registrosEnviados);
    }

    @Transactional
    public void fallar(SyncLog syncLog, String errorMensaje) {
        syncLog.setEstado(SyncLogEstado.FALLIDO);
        syncLog.setErrorMensaje(errorMensaje);
        syncLog.setFinishedAt(Instant.now());
        syncLogRepository.save(syncLog);
        log.error("SyncLog FALLIDO tipo={} error={}", syncLog.getTipoSync(), errorMensaje);
    }

    @Transactional
    public void logConectividad(String estado, Long duracionOfflineMs) {
        String detalle = estado.equals("ONLINE") && duracionOfflineMs != null
                ? String.format("Reconexión tras %d segundos offline", duracionOfflineMs / 1000)
                : "Pérdida de conectividad detectada";

        SyncLog syncLog = SyncLog.builder()
                .tipoSync(TipoSync.CONNECTIVITY)
                .detalle(detalle)
                .registrosEnviados(0)
                .reintentos(0)
                .build();
        syncLog.setEstado(SyncLogEstado.COMPLETADO);
        syncLog.setFinishedAt(Instant.now());
        syncLogRepository.save(syncLog);
        log.info("Conectividad — estado={} detalle={}", estado, detalle);
    }

    public Instant getUltimaSync(TipoSync tipoSync) {
        return syncLogRepository
                .findTopByTipoSyncAndEstadoOrderByFinishedAtDesc(tipoSync, SyncLogEstado.COMPLETADO)
                .map(SyncLog::getFinishedAt)
                .orElse(null);
    }
}