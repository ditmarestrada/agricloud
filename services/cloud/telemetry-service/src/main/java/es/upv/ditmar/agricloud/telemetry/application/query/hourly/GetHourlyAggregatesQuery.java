package es.upv.ditmar.agricloud.telemetry.application.query.hourly;

import es.upv.ditmar.agricloud.telemetry.application.dto.HourlyAggregateHistoryDto;
import es.upv.ditmar.agricloud.telemetry.application.query.Query;
import lombok.Value;

import java.time.Instant;

@Value
public class GetHourlyAggregatesQuery implements Query<HourlyAggregateHistoryDto> {
    String tenantId;
    String parcelaId;
    String tipoSensor;
    Instant desde;
    Instant hasta;
}