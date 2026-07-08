package es.upv.ditmar.agricloud.telemetry.domain.model;

import com.github.f4b6a3.ulid.UlidCreator;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.time.Instant;

@Getter
@AllArgsConstructor
public class DailySummary {

    private final String id;
    private final String tenantId;
    private final String fincaId;
    private final String parcelaId;
    private final Instant dayStart;
    private final Double humedadMedia;
    private final Double temperaturaMedia;
    private final Integer lecturasRecibidas;
    private final Integer alertasCriticas;
    private final Integer riegosNormales;
    private final Integer riegosUrgentes;
    private final Instant receivedAt;

    public static DailySummary from(
            String tenantId, String fincaId, String parcelaId,
            Instant dayStart, Double humedadMedia, Double temperaturaMedia,
            Integer lecturasRecibidas, Integer alertasCriticas,
            Integer riegosNormales, Integer riegosUrgentes) {
        return new DailySummary(
                UlidCreator.getUlid().toString(),
                tenantId, fincaId, parcelaId,
                dayStart, humedadMedia, temperaturaMedia,
                lecturasRecibidas, alertasCriticas,
                riegosNormales, riegosUrgentes,
                Instant.now()
        );
    }
}