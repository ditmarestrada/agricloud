package es.upv.ditmar.agricloud.telemetry.domain.model;

import com.github.f4b6a3.ulid.UlidCreator;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.time.Instant;

@Getter
@AllArgsConstructor
public class LecturaAlert {

    private final String id;
    private final String tenantId;
    private final String fincaId;
    private final String parcelaId;
    private final String deviceId;
    private final TipoSensor tipoSensor;
    private final Double valor;
    private final String unidad;
    private final Double confianza;
    private final String accionTomada;
    private final Instant occurredAt;
    private final Instant receivedAt;

    public static LecturaAlert from(
            String tenantId, String fincaId, String parcelaId,
            String deviceId, TipoSensor tipoSensor, Double valor, String unidad,
            Double confianza, String accionTomada, Instant occurredAt) {
        return new LecturaAlert(
                UlidCreator.getUlid().toString(),
                tenantId, fincaId, parcelaId, deviceId,
                tipoSensor, valor, unidad, confianza, accionTomada,
                occurredAt, Instant.now()
        );
    }

    public boolean esCritica() {
        return true; // todas las LecturaAlert son críticas por definición
    }
}