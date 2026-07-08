package es.upv.ditmar.agricloud.edge.ai.scheduler;

import es.upv.ditmar.agricloud.edge.ai.accumulator.ParcelaAccumulator;
import es.upv.ditmar.agricloud.edge.ai.accumulator.SensorAccumulator;
import es.upv.ditmar.agricloud.edge.ai.model.HourlyAggregate;
import es.upv.ditmar.agricloud.edge.ai.model.TipoSensor;
import es.upv.ditmar.agricloud.edge.ai.repository.HourlyAggregateRepository;
import es.upv.ditmar.agricloud.edge.ai.repository.SensorReadingRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Component
@RequiredArgsConstructor
public class HourlyAggregateScheduler {

    private final ParcelaAccumulator parcelaAccumulator;
    private final HourlyAggregateRepository hourlyAggregateRepository;
    private final SensorReadingRepository sensorReadingRepository;

    @Scheduled(cron = "${scheduling.hourly-cron}")
    @Transactional
    public void calcularAgregadosHorarios() {
        log.info("Calculando agregados horarios desde acumulador...");
        Instant periodStart = Instant.now().truncatedTo(ChronoUnit.HOURS);
        int total = 0;

        ConcurrentHashMap<ParcelaAccumulator.ParcelaKey,
                ConcurrentHashMap<TipoSensor, SensorAccumulator>> all =
                parcelaAccumulator.getAll();

        for (var parcelaEntry : all.entrySet()) {
            ParcelaAccumulator.ParcelaKey key = parcelaEntry.getKey();

            for (var sensorEntry : parcelaEntry.getValue().entrySet()) {
                TipoSensor tipoSensor = sensorEntry.getKey();
                SensorAccumulator acc = sensorEntry.getValue();

                if (!acc.hasData()) continue;

                guardarAgregado(key.tenantId(),
                        key.fincaId(),
                        key.parcelaId(),
                        tipoSensor, periodStart,
                        acc.getMedia(), acc.getMin(), acc.getMax(), acc.getCount(), acc.getUnidad());

                parcelaAccumulator.reset(key.tenantId(),  key.fincaId(), key.parcelaId(), tipoSensor);
                total++;
            }
        }

        // Marcar lecturas como agregadas en BD
        Instant hasta = periodStart;
        Instant desde = hasta.minus(1, ChronoUnit.HOURS);
        marcarLecturasAgregadas(desde, hasta);

        log.info("Agregados horarios calculados desde acumulador: {} registros", total);
    }

    /**
     * Calcula agregados desde BD — usado en recuperación tras reinicio.
     * Llamado por StartupRecoveryService al detectar lecturas sin agregar.
     */
    @Transactional
    public void calcularDesdeDB(Instant hasta) {
        Instant desde = hasta.minus(24, ChronoUnit.HOURS);
        log.info("Recuperando agregados desde BD tras reinicio — desde={} hasta={}", desde, hasta);

        List<SensorReadingRepository.HourlyProjection> proyecciones =
                sensorReadingRepository.calcularAgregadoDesdeDB(desde, hasta);

        if (proyecciones.isEmpty()) {
            log.info("Sin lecturas pendientes de agregar en BD");
            return;
        }

        for (SensorReadingRepository.HourlyProjection p : proyecciones) {
            TipoSensor tipoSensor = TipoSensor.valueOf(p.getTipoSensor());
            guardarAgregado(
                    p.getTenantId(),
                    p.getFincaId(),
                    p.getParcelaId(),
                    tipoSensor, p.getPeriodStart(),
                    p.getValorMedio(), p.getValorMinimo(),
                    p.getValorMaximo(), p.getNumLecturas(), p.getUnidad());
        }

        marcarLecturasAgregadas(desde, hasta);
        log.info("Agregados calculados desde BD: {} registros", proyecciones.size());
    }

    private void guardarAgregado(String tenantId, String fincaId, String parcelaId,
                                 TipoSensor tipoSensor, Instant periodStart,
                                 double media, double min, double max, int count, String unidad) {
        HourlyAggregate aggregate = HourlyAggregate.builder()
                .tenantId(tenantId)
                .fincaId(fincaId)
                .parcelaId(parcelaId)
                .tipoSensor(tipoSensor)
                .periodStart(periodStart)
                .valorMedio(media)
                .valorMinimo(min)
                .valorMaximo(max)
                .numLecturas(count)
                .unidad(unidad)
                .build();
        hourlyAggregateRepository.save(aggregate);
    }

    private void marcarLecturasAgregadas(Instant desde, Instant hasta) {
        List<String> ids = sensorReadingRepository.findIdsNoAgregados(hasta);
        if (!ids.isEmpty()) {
            sensorReadingRepository.markAsAgregado(ids);
            log.debug("Marcadas {} lecturas como agregadas", ids.size());
        }
    }
}