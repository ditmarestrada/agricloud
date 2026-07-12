package es.upv.ditmar.agricloud.telemetry.infrastructure.persistence;

import es.upv.ditmar.agricloud.telemetry.application.dto.HourlyAggregateHistoryDto;
import es.upv.ditmar.agricloud.telemetry.application.dto.HourlyDataPoint;
import es.upv.ditmar.agricloud.telemetry.application.dto.LatestHourlyDto;
import es.upv.ditmar.agricloud.telemetry.application.port.HourlyAggregateQueryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;

@Repository
@RequiredArgsConstructor
public class TimescaleHourlyAggregateQueryRepository implements HourlyAggregateQueryRepository {

    private final HourlyAggregateJpaRepository hourlyAggregateJpaRepository;

    @Override
    public HourlyAggregateHistoryDto findHistory(String tenantId, String parcelaId,
                                                 String tipoSensor, Instant desde,
                                                 Instant hasta) {
        List<HourlyDataPoint> puntos =
                hourlyAggregateJpaRepository.findHistory(
                        tenantId, parcelaId, tipoSensor, desde, hasta);

        return HourlyAggregateHistoryDto.builder()
                .parcelaId(parcelaId)
                .tipoSensor(tipoSensor)
                .unidad(puntos.isEmpty() ? null : null) // unidad viene del primer punto
                .agregados(puntos)
                .build();
    }

    @Override
    public List<LatestHourlyDto> findLatestByParcela(String tenantId, String parcelaId) {
        return hourlyAggregateJpaRepository.findLatestByParcela(tenantId, parcelaId);
    }
}