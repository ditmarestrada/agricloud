package es.upv.ditmar.agricloud.telemetry.application.command.ingest;

import es.upv.ditmar.agricloud.telemetry.application.command.Command;
import lombok.Value;

import java.time.Instant;

@Value
public class IngestDailyCommand implements Command<Void> {
    String tenantId;
    String fincaId;
    String parcelaId;
    Instant dayStart;
    Double humedadMedia;
    Double temperaturaMedia;
    Integer lecturasRecibidas;
    Integer alertasCriticas;
    Integer riegosNormales;
    Integer riegosUrgentes;
}