package es.upv.ditmar.agricloud.telemetry.application.query.daily;

import es.upv.ditmar.agricloud.telemetry.application.dto.DailySummaryDto;
import es.upv.ditmar.agricloud.telemetry.application.query.Query;
import lombok.Value;
import org.springframework.data.domain.Page;

import java.time.Instant;

@Value
public class GetDailySummaryQuery implements Query<Page<DailySummaryDto>> {
    String tenantId;
    String parcelaId;
    Instant desde;
    Instant hasta;
    int page;
    int size;
}