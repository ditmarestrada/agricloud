package es.upv.ditmar.agricloud.telemetry.domain.model;

import com.github.f4b6a3.ulid.UlidCreator;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.time.Instant;

@Getter
@AllArgsConstructor
public class HourlyAggregate {

    private final String id;
    private final String tenantId;
    private final String fincaId;
    private final String parcelaId;
    private final String tipoSensor;
    private final Instant periodStart;
    private final Double valorMedio;
    private final Double valorMinimo;
    private final Double valorMaximo;
    private final Integer numLecturas;
    private final String unidad;
    private final Instant receivedAt;

    public static HourlyAggregate from(
            String tenantId, String fincaId, String parcelaId,
            String tipoSensor, Instant periodStart,
            Double valorMedio, Double valorMinimo,
            Double valorMaximo, Integer numLecturas, String unidad) {
        return new HourlyAggregate(
                UlidCreator.getUlid().toString(),
                tenantId, fincaId, parcelaId,
                tipoSensor, periodStart,
                valorMedio, valorMinimo, valorMaximo,
                numLecturas, unidad, 
                Instant.now()
        );
    }
}