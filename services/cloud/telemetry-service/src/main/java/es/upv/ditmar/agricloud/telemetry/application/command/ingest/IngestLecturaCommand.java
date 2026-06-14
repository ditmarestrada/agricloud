package es.upv.ditmar.agricloud.telemetry.application.command.ingest;

import es.upv.ditmar.agricloud.telemetry.application.command.Command;
import es.upv.ditmar.agricloud.telemetry.domain.model.TipoAgregado;
import es.upv.ditmar.agricloud.telemetry.domain.model.TipoLectura;
import lombok.Value;

import java.time.Instant;

@Value
public class IngestLecturaCommand implements Command<Void> {
    String tenantId;
    String deviceId;
    String parcelaId;
    String fincaId;
    TipoLectura tipo;
    TipoAgregado agregado;
    Double valor;
    String unidad;
    Instant timestamp;
}
