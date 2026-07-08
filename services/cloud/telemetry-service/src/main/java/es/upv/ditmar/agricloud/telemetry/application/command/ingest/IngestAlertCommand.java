package es.upv.ditmar.agricloud.telemetry.application.command.ingest;

import es.upv.ditmar.agricloud.telemetry.application.command.Command;
import es.upv.ditmar.agricloud.telemetry.domain.model.TipoSensor;
import lombok.Value;

import java.time.Instant;

@Value
public class IngestAlertCommand implements Command<Void> {
    String tenantId;
    String fincaId;
    String parcelaId;
    String deviceId;
    TipoSensor tipoSensor;
    Double valor;
    String unidad;
    Double confianza;
    String accionTomada;
    Instant occurredAt;
}