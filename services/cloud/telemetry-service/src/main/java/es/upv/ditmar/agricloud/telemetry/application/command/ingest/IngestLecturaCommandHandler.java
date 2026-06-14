package es.upv.ditmar.agricloud.telemetry.application.command.ingest;

import es.upv.ditmar.agricloud.telemetry.application.command.CommandHandler;
import es.upv.ditmar.agricloud.telemetry.domain.event.LecturaRecibidaEvent;
import es.upv.ditmar.agricloud.telemetry.domain.model.LecturaSensor;
import es.upv.ditmar.agricloud.telemetry.domain.port.LecturaRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Slf4j
@Component
@RequiredArgsConstructor
public class IngestLecturaCommandHandler implements CommandHandler<IngestLecturaCommand, Void> {

    private final LecturaRepository lecturaRepository;
    private final ApplicationEventPublisher eventPublisher;

    @Override
    @Transactional
    public Void handle(IngestLecturaCommand command) {
        LecturaSensor lectura = LecturaSensor.from(command);
        lecturaRepository.save(lectura);
        log.debug("Lectura persistida: device={} tipo={} valor={}", lectura.getDeviceId(), lectura.getTipo(), lectura.getValor());
        eventPublisher.publishEvent(new LecturaRecibidaEvent(lectura, Instant.now()));
        return null;
    }
}
