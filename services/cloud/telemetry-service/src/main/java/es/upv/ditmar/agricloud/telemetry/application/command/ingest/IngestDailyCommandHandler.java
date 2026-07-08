package es.upv.ditmar.agricloud.telemetry.application.command.ingest;

import es.upv.ditmar.agricloud.telemetry.application.command.CommandHandler;
import es.upv.ditmar.agricloud.telemetry.domain.model.DailySummary;
import es.upv.ditmar.agricloud.telemetry.domain.port.DailySummaryRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class IngestDailyCommandHandler implements CommandHandler<IngestDailyCommand, Void> {

    private final DailySummaryRepository dailySummaryRepository;

    @Override
    public Void handle(IngestDailyCommand command) {
        DailySummary summary = DailySummary.from(
                command.getTenantId(),
                command.getFincaId(),
                command.getParcelaId(),
                command.getDayStart(),
                command.getHumedadMedia(),
                command.getTemperaturaMedia(),
                command.getLecturasRecibidas(),
                command.getAlertasCriticas(),
                command.getRiegosNormales(),
                command.getRiegosUrgentes()
        );

        dailySummaryRepository.save(summary);
        log.info("Resumen diario guardado — tenantId={} parcelaId={}",
                command.getTenantId(), command.getParcelaId());
        return null;
    }
}