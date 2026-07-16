package es.upv.ditmar.agricloud.telemetry.application.command.ingest;

import es.upv.ditmar.agricloud.telemetry.application.command.Command;
import es.upv.ditmar.agricloud.telemetry.domain.model.TipoSensor;
import lombok.Value;

import java.time.Instant;

@Value
public class IngestAlertEdgeCommand implements Command<Void> {
    String id;
    String tenantId;
    String fincaId;
    String parcelaId;
    String deviceId;
    TipoSensor tipoSensor;
    Double valor;
    String unidad;
    String tipoAlerta;
    String severidad;
    Double confianza;
    String accionTomada;
    Integer duracionMinutos;
    String decision;
    Instant occurredAt;
}