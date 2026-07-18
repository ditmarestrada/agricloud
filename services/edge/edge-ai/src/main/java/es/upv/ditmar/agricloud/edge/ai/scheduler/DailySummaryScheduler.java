package es.upv.ditmar.agricloud.edge.ai.scheduler;

import es.upv.ditmar.agricloud.edge.ai.model.DailySummary;
import es.upv.ditmar.agricloud.edge.ai.model.DecisionRiego;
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
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Component
@RequiredArgsConstructor
public class DailySummaryScheduler {

    private final HourlyAggregateRepository hourlyAggregateRepository;
    private final EdgeAlertRepository edgeAlertRepository;
    private final IrrigationDecisionRepository irrigationDecisionRepository;
    private final DailySummaryRepository dailySummaryRepository;

    @Scheduled(cron = "${scheduling.daily-cron}")
    @Transactional
    public void calcularResumenDiario() {
        log.info("Calculando resúmenes diarios...");

        Instant dayEnd   = Instant.now().truncatedTo(ChronoUnit.DAYS); // hoy 00:00
        Instant dayStart = dayEnd.minus(1, ChronoUnit.DAYS);           // ayer 00:00

        // 1 query — resumen de hourly aggregates por parcela
        List<HourlyAggregateRepository.DailySummaryProjection> resumenes =
                hourlyAggregateRepository.calcularResumenDiario(dayStart, dayEnd);

        if (resumenes.isEmpty()) {
            log.info("Sin datos para calcular resumen diario");
            return;
        }

        // 1 query — alertas por parcela
        Map<String, Long> alertasPorParcela = edgeAlertRepository
                .countAlertasByParcela(dayStart, dayEnd)
                .stream()
                .collect(Collectors.toMap(
                        EdgeAlertRepository.ParcelaCountProjection::getParcelaId,
                        EdgeAlertRepository.ParcelaCountProjection::getTotal));

        // 1 query — riegos por parcela y decisión
        Map<String, Map<String, Long>> riegosPorParcela = irrigationDecisionRepository
                .countRiegosByParcelaAndDecision(dayStart, dayEnd)
                .stream()
                .collect(Collectors.groupingBy(
                        IrrigationDecisionRepository.ParcelaDecisionCountProjection::getParcelaId,
                        Collectors.toMap(
                                p -> p.getDecision(),
                                IrrigationDecisionRepository.ParcelaDecisionCountProjection::getTotal)));

        // Construir DailySummary por parcela — sin queries adicionales
        int total = 0;
        for (HourlyAggregateRepository.DailySummaryProjection resumen : resumenes) {
            long alertas  = alertasPorParcela
                    .getOrDefault(resumen.getParcelaId(), 0L);
            long normales = riegosPorParcela
                    .getOrDefault(resumen.getParcelaId(), Map.of())
                    .getOrDefault(DecisionRiego.REGAR.name(), 0L);
            long urgentes = riegosPorParcela
                    .getOrDefault(resumen.getParcelaId(), Map.of())
                    .getOrDefault(DecisionRiego.CRITICO.name(), 0L);

            DailySummary summary = DailySummary.builder()
                    .tenantId(resumen.getTenantId())
                    .fincaId(resumen.getFincaId())
                    .parcelaId(resumen.getParcelaId())
                    .dayStart(dayStart)
                    .humedadMedia(resumen.getHumedadMedia())
                    .temperaturaMedia(resumen.getTemperaturaMedia())
                    .lecturasRecibidas(resumen.getLecturasRecibidas() != null
                            ? resumen.getLecturasRecibidas() : 0)
                    .alertasCriticas((int) alertas)
                    .riegosNormales((int) normales)
                    .riegosUrgentes((int) urgentes)
                    .build();

            dailySummaryRepository.save(summary);
            total++;
        }

        log.info("Resúmenes diarios calculados: {} parcelas procesadas", total);
    }
}