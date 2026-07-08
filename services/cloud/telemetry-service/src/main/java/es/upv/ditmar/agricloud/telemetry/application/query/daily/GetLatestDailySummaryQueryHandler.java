package es.upv.ditmar.agricloud.telemetry.application.query.daily;

import es.upv.ditmar.agricloud.telemetry.application.dto.DailySummaryDto;
import es.upv.ditmar.agricloud.telemetry.application.query.QueryHandler;
import es.upv.ditmar.agricloud.telemetry.application.port.DailySummaryQueryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
@RequiredArgsConstructor
public class GetLatestDailySummaryQueryHandler
        implements QueryHandler<GetLatestDailySummaryQuery, Optional<DailySummaryDto>> {

    private final DailySummaryQueryRepository dailySummaryQueryRepository;

    @Override
    public Optional<DailySummaryDto> handle(GetLatestDailySummaryQuery query) {
        return dailySummaryQueryRepository.findLatestByParcela(
                query.getTenantId(),
                query.getParcelaId());
    }
}