package es.upv.ditmar.agricloud.telemetry.application.query.hourly;

import es.upv.ditmar.agricloud.telemetry.application.dto.HourlyAggregateHistoryDto;
import es.upv.ditmar.agricloud.telemetry.application.query.QueryHandler;
import es.upv.ditmar.agricloud.telemetry.application.port.HourlyAggregateQueryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class GetHourlyAggregatesQueryHandler
        implements QueryHandler<GetHourlyAggregatesQuery, HourlyAggregateHistoryDto> {

    private final HourlyAggregateQueryRepository hourlyAggregateQueryRepository;

    @Override
    public HourlyAggregateHistoryDto handle(GetHourlyAggregatesQuery query) {
        return hourlyAggregateQueryRepository.findHistory(
                query.getTenantId(),
                query.getParcelaId(),
                query.getTipoSensor(),
                query.getDesde(),
                query.getHasta());
    }
}