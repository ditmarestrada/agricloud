package es.upv.ditmar.agricloud.edge.ai.scheduler;

import es.upv.ditmar.agricloud.edge.ai.accumulator.ParcelaAccumulator;
import es.upv.ditmar.agricloud.edge.ai.accumulator.SensorAccumulator;
import es.upv.ditmar.agricloud.edge.ai.model.HourlyAggregate;
import es.upv.ditmar.agricloud.edge.ai.model.TipoSensor;
import es.upv.ditmar.agricloud.edge.ai.repository.HourlyAggregateRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Component
@RequiredArgsConstructor
public class HourlyAggregateScheduler {

    private final ParcelaAccumulator parcelaAccumulator;
    private final HourlyAggregateRepository hourlyAggregateRepository;

    @Scheduled(cron = "${scheduling.hourly-cron}")
    @Transactional
    public void calcularAgregadosHorarios() {
        log.info("Calculando agregados horarios...");
        Instant periodStart = Instant.now().truncatedTo(ChronoUnit.HOURS);
        int total = 0;

        for (var parcelaEntry : parcelaAccumulator.getAll().entrySet()) {
            ParcelaAccumulator.ParcelaKey key = parcelaEntry.getKey();
            ConcurrentHashMap<TipoSensor, SensorAccumulator> sensorMap = parcelaEntry.getValue();

            for (var sensorEntry : sensorMap.entrySet()) {
                TipoSensor tipoSensor = sensorEntry.getKey();
                SensorAccumulator acc = sensorEntry.getValue();

                if (!acc.hasData()) continue;

                HourlyAggregate aggregate = HourlyAggregate.builder()
                        .tenantId(key.tenantId())
                        .parcelaId(key.parcelaId())
                        .tipoSensor(tipoSensor)
                        .periodStart(periodStart)
                        .valorMedio(acc.getMedia())
                        .valorMinimo(acc.getMin())
                        .valorMaximo(acc.getMax())
                        .numLecturas(acc.getCount())
                        .build();

                hourlyAggregateRepository.save(aggregate);
                parcelaAccumulator.reset(key.tenantId(), key.parcelaId(), tipoSensor);
                total++;
            }
        }

        log.info("Agregados horarios calculados: {} registros guardados", total);
    }
}