package es.upv.ditmar.agricloud.telemetry.application.command.ingest;

import es.upv.ditmar.agricloud.telemetry.application.command.CommandHandler;
import es.upv.ditmar.agricloud.telemetry.domain.event.LecturaRecibidaEvent;
import es.upv.ditmar.agricloud.telemetry.domain.model.LecturaEdgeAlert;
import es.upv.ditmar.agricloud.telemetry.domain.port.AlertEdgeRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

import java.time.Instant;

@Slf4j
@Component
@RequiredArgsConstructor
public class IngestAlertEdgeCommandHandler implements CommandHandler<IngestAlertEdgeCommand, Void> {

    private final AlertEdgeRepository alertEdgeRepository;
    private final ApplicationEventPublisher eventPublisher;

    @Override
    public Void handle(IngestAlertEdgeCommand command) {
        LecturaEdgeAlert alert = LecturaEdgeAlert.from(
                command.getId(),
                command.getTenantId(),
                command.getFincaId(),
                command.getParcelaId(),
                command.getDeviceId(),
                command.getTipoSensor(),
                command.getValor(),
                command.getUnidad(),
                command.getTipoAlerta(),
                command.getSeveridad(),
                command.getConfianza(),
                command.getAccionTomada(),
                command.getDuracionMinutos(),
                command.getDecision(),
                command.getOccurredAt()
        );

        alertEdgeRepository.save(alert);
        log.info("Alerta guardada — id={} tenantId={} parcelaId={} tipoSensor={} tipoAlerta={} severidad={}",
                alert.getId(),
                alert.getTenantId(),
                alert.getParcelaId(),
                alert.getTipoSensor(),
                alert.getTipoAlerta(),
                alert.getSeveridad());

        eventPublisher.publishEvent(new LecturaRecibidaEvent(alert, Instant.now()));
        return null;
    }
}