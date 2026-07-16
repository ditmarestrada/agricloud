package es.upv.ditmar.agricloud.telemetry.domain.model;

import com.github.f4b6a3.ulid.UlidCreator;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.time.Instant;

@Getter
@AllArgsConstructor
public class LecturaEdgeAlert {

    private final String id;
    private final String tenantId;
    private final String fincaId;
    private final String parcelaId;
    private final String deviceId;
    private final TipoSensor tipoSensor;
    private final Double valor;
    private final String unidad;
    private final String tipoAlerta;
    private final String severidad;
    private final Double confianza;
    private final String accionTomada;
    private final Integer duracionMinutos;
    private final String decision;
    private final Instant occurredAt;
    private final Instant receivedAt;

    public static LecturaEdgeAlert from(
            String id,
            String tenantId,
            String fincaId,
            String parcelaId,
            String deviceId,
            TipoSensor tipoSensor,
            Double valor,
            String unidad,
            String tipoAlerta,
            String severidad,
            Double confianza,
            String accionTomada,
            Integer duracionMinutos,
            String decision,
            Instant occurredAt) {

        return new LecturaEdgeAlert(
                id != null ? id : UlidCreator.getUlid().toString(),
                tenantId,
                fincaId,
                parcelaId,
                deviceId,
                tipoSensor,
                valor,
                unidad,
                tipoAlerta,
                severidad,
                confianza,
                accionTomada,
                duracionMinutos,
                decision,
                occurredAt,
                Instant.now()
        );
    }

    public boolean esCritica() {
        return "CRITICAL".equalsIgnoreCase(severidad);
    }
}