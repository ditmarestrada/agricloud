package es.upv.ditmar.agricloud.telemetry.application.command.ingest;

import es.upv.ditmar.agricloud.telemetry.application.command.CommandHandler;
import es.upv.ditmar.agricloud.telemetry.domain.model.HourlyAggregate;
import es.upv.ditmar.agricloud.telemetry.domain.port.HourlyAggregateRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class IngestHourlyCommandHandler implements CommandHandler<IngestHourlyCommand, Void> {

    private final HourlyAggregateRepository hourlyAggregateRepository;

    @Override
    public Void handle(IngestHourlyCommand command) {
        HourlyAggregate aggregate = HourlyAggregate.from(
                command.getTenantId(),
                command.getFincaId(),
                command.getParcelaId(),
                command.getTipoSensor(),
                command.getPeriodStart(),
                command.getValorMedio(),
                command.getValorMinimo(),
                command.getValorMaximo(),
                command.getNumLecturas(),
                command.getUnidad()
        );

        hourlyAggregateRepository.save(aggregate);
        log.info("Agregado horario guardado — tenantId={} parcelaId={} tipoSensor={}",
                command.getTenantId(), command.getParcelaId(), command.getTipoSensor());
        return null;
    }
}