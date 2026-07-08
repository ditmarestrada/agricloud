package es.upv.ditmar.agricloud.telemetry.application.query.daily;

import es.upv.ditmar.agricloud.telemetry.application.dto.DailySummaryDto;
import es.upv.ditmar.agricloud.telemetry.application.query.Query;
import lombok.Value;

import java.util.Optional;

@Value
public class GetLatestDailySummaryQuery implements Query<Optional<DailySummaryDto>> {
    String tenantId;
    String parcelaId;
}