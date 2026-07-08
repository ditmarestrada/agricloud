package es.upv.ditmar.agricloud.telemetry.application.query.daily;

import es.upv.ditmar.agricloud.telemetry.application.dto.DailySummaryDto;
import es.upv.ditmar.agricloud.telemetry.application.query.QueryHandler;
import es.upv.ditmar.agricloud.telemetry.application.port.DailySummaryQueryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class GetDailySummaryQueryHandler
        implements QueryHandler<GetDailySummaryQuery, Page<DailySummaryDto>> {

    private final DailySummaryQueryRepository dailySummaryQueryRepository;

    @Override
    public Page<DailySummaryDto> handle(GetDailySummaryQuery query) {
        return dailySummaryQueryRepository.findByParcela(
                query.getTenantId(),
                query.getParcelaId(),
                query.getDesde(),
                query.getHasta(),
                PageRequest.of(query.getPage(), query.getSize()));
    }
}