package es.upv.ditmar.agricloud.telemetry.application.port;

import es.upv.ditmar.agricloud.telemetry.application.dto.HourlyAggregateHistoryDto;
import es.upv.ditmar.agricloud.telemetry.application.dto.LatestHourlyDto;

import java.time.Instant;
import java.util.List;

public interface HourlyAggregateQueryRepository {

    HourlyAggregateHistoryDto findHistory(
            String tenantId, String parcelaId,
            String tipoSensor, Instant desde, Instant hasta);

    List<LatestHourlyDto> findLatestByParcela(String tenantId, String parcelaId);
}