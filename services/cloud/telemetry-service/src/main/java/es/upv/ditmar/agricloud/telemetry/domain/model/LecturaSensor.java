package es.upv.ditmar.agricloud.telemetry.domain.model;

import com.github.f4b6a3.ulid.UlidCreator;
import es.upv.ditmar.agricloud.telemetry.application.command.ingest.IngestLecturaCommand;
import lombok.Value;

import java.time.Instant;

@Value
public class LecturaSensor {
    String id;
    String tenantId;
    String deviceId;
    String parcelaId;
    String fincaId;
    TipoLectura tipo;
    TipoAgregado agregado;
    Double valor;
    String unidad;
    Instant timestamp;
    Instant receivedAt;

    public static LecturaSensor from(IngestLecturaCommand command) {
        return new LecturaSensor(
                UlidCreator.getUlid().toString(),
                command.getTenantId(),
                command.getDeviceId(),
                command.getParcelaId(),
                command.getFincaId(),
                command.getTipo(),
                command.getAgregado(),
                command.getValor(),
                command.getUnidad(),
                command.getTimestamp(),
                Instant.now()
        );
    }
}
