package es.upv.ditmar.agricloud.telemetry.domain.model;

import com.github.f4b6a3.ulid.UlidCreator;
import es.upv.ditmar.agricloud.telemetry.application.command.ingest.IngestLecturaCommand;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.time.Instant;

@Getter
@AllArgsConstructor
public class LecturaSensor {
    private final String id;
    private final String tenantId;
    private final String deviceId;
    private final String parcelaId;
    private final String fincaId;
    private final TipoLectura tipo;
    private final TipoAgregado agregado;
    private final Double valor;
    private final String unidad;
    private final Instant timestamp;
    private final Instant receivedAt;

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

    // Comportamiento del dominio — evita clase anémica
    public boolean esCritica() {
        return agregado == TipoAgregado.ALERT;
    }

    public boolean esAgregadoHorario() {
        return agregado == TipoAgregado.HOURLY;
    }

    public boolean esAgregadoDiario() {
        return agregado == TipoAgregado.DAILY;
    }
}