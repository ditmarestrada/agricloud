package es.upv.ditmar.agricloud.telemetry.application.command.ingest;

import es.upv.ditmar.agricloud.telemetry.application.command.CommandHandler;
import es.upv.ditmar.agricloud.telemetry.domain.event.LecturaRecibidaEvent;
import es.upv.ditmar.agricloud.telemetry.domain.event.TelemetryIntegrationEvent;
import es.upv.ditmar.agricloud.telemetry.domain.model.LecturaAlert;
import es.upv.ditmar.agricloud.telemetry.domain.port.AlertRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

import java.time.Instant;

@Slf4j
@Component
@RequiredArgsConstructor
public class IngestAlertCommandHandler implements CommandHandler<IngestAlertCommand, Void> {

    private final AlertRepository alertRepository;
    private final ApplicationEventPublisher eventPublisher;

    @Override
    public Void handle(IngestAlertCommand command) {
        LecturaAlert alert = LecturaAlert.from(
                command.getTenantId(),
                command.getFincaId(),
                command.getParcelaId(),
                command.getDeviceId(),
                command.getTipoSensor(),
                command.getValor(),
                command.getUnidad(),
                command.getConfianza(),
                command.getAccionTomada(),
                command.getOccurredAt()
        );

        alertRepository.save(alert);
        log.info("Alerta guardada — tenantId={} parcelaId={} tipoSensor={}",
                alert.getTenantId(), alert.getParcelaId(), alert.getTipoSensor());
        
        eventPublisher.publishEvent(new LecturaRecibidaEvent(alert, Instant.now()));
        return null;
    }
}