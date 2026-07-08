package es.upv.ditmar.agricloud.telemetry.application.command.ingest;

import es.upv.ditmar.agricloud.telemetry.application.command.Command;
import lombok.Value;

import java.time.Instant;

@Value
public class IngestHourlyCommand implements Command<Void> {
    String tenantId;
    String fincaId;
    String parcelaId;
    String tipoSensor;
    Instant periodStart;
    Double valorMedio;
    Double valorMinimo;
    Double valorMaximo;
    Integer numLecturas;
    String unidad;
}