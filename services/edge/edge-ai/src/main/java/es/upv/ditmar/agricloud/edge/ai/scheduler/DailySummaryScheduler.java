package es.upv.ditmar.agricloud.edge.ai.scheduler;

import es.upv.ditmar.agricloud.edge.ai.accumulator.ParcelaAccumulator;
import es.upv.ditmar.agricloud.edge.ai.model.DailySummary;
import es.upv.ditmar.agricloud.edge.ai.model.DecisionRiego;
import es.upv.ditmar.agricloud.edge.ai.model.TipoSensor;
import es.upv.ditmar.agricloud.edge.ai.repository.DailySummaryRepository;
import es.upv.ditmar.agricloud.edge.ai.repository.EdgeAlertRepository;
import es.upv.ditmar.agricloud.edge.ai.repository.HourlyAggregateRepository;
import es.upv.ditmar.agricloud.edge.ai.repository.IrrigationDecisionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

@Slf4j
@Component
@RequiredArgsConstructor
public class DailySummaryScheduler {

    private final ParcelaAccumulator parcelaAccumulator;
    private final HourlyAggregateRepository hourlyAggregateRepository;
    private final EdgeAlertRepository edgeAlertRepository;
    private final DailySummaryRepository dailySummaryRepository;
    private final IrrigationDecisionRepository irrigationDecisionRepository;

    @Scheduled(cron = "${scheduling.daily-cron}")
    @Transactional
    public void calcularResumenDiario() {
        log.info("Calculando resúmenes diarios...");

        Instant dayStart = Instant.now().truncatedTo(ChronoUnit.DAYS);
        Instant dayEnd   = dayStart.plus(1, ChronoUnit.DAYS);
        int total = 0;

        for (ParcelaAccumulator.ParcelaKey key : parcelaAccumulator.getAll().keySet()) {

            Double humedadMedia = hourlyAggregateRepository.calcularMediaDelDia(
                    key.parcelaId(), TipoSensor.HUMEDAD_SUELO, dayStart, dayEnd);

            Double temperaturaMedia = hourlyAggregateRepository.calcularMediaDelDia(
                    key.parcelaId(), TipoSensor.TEMPERATURA, dayStart, dayEnd);

            Integer lecturasRecibidas = hourlyAggregateRepository.sumarLecturasDelDia(
                    key.parcelaId(), dayStart, dayEnd);

            long alertasCriticas = edgeAlertRepository.countByParcelaIdAndOccurredAtBetween(
                    key.parcelaId(), dayStart, dayEnd);

            long riegosNormales = irrigationDecisionRepository
                    .countByParcelaIdAndDecisionAndOccurredAtBetween(
                            key.parcelaId(), DecisionRiego.REGAR, dayStart, dayEnd);

            long riegosUrgentes = irrigationDecisionRepository
                    .countByParcelaIdAndDecisionAndOccurredAtBetween(
                            key.parcelaId(), DecisionRiego.CRITICO, dayStart, dayEnd);

            DailySummary summary = DailySummary.builder()
                    .tenantId(key.tenantId())
                    .parcelaId(key.parcelaId())
                    .dayStart(dayStart)
                    .humedadMedia(humedadMedia)
                    .temperaturaMedia(temperaturaMedia)
                    .lecturasRecibidas(lecturasRecibidas != null ? lecturasRecibidas : 0)
                    .alertasCriticas((int) alertasCriticas)
                    .riegosNormales((int) riegosNormales)
                    .riegosUrgentes((int) riegosUrgentes)
                    .build();

            dailySummaryRepository.save(summary);
            total++;
        }

        log.info("Resúmenes diarios calculados: {} parcelas procesadas", total);
    }
}