package es.upv.ditmar.agricloud.telemetry.application.query.hourly;

import es.upv.ditmar.agricloud.telemetry.application.dto.LatestHourlyDto;
import es.upv.ditmar.agricloud.telemetry.application.dto.ParcelaSummaryDto;
import es.upv.ditmar.agricloud.telemetry.application.query.QueryHandler;
import es.upv.ditmar.agricloud.telemetry.application.port.DailySummaryQueryRepository;
import es.upv.ditmar.agricloud.telemetry.application.port.HourlyAggregateQueryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
public class GetLatestHourlyByParcelaQueryHandler
        implements QueryHandler<GetLatestHourlyByParcelaQuery, ParcelaSummaryDto> {

    private final HourlyAggregateQueryRepository hourlyAggregateQueryRepository;
    private final DailySummaryQueryRepository dailySummaryQueryRepository;

    @Override
    public ParcelaSummaryDto handle(GetLatestHourlyByParcelaQuery query) {
        List<LatestHourlyDto> sensores = hourlyAggregateQueryRepository
                .findLatestByParcela(query.getTenantId(), query.getParcelaId());

        var resumenHoy = dailySummaryQueryRepository
                .findLatestByParcela(query.getTenantId(), query.getParcelaId())
                .orElse(null);

        return ParcelaSummaryDto.builder()
                .parcelaId(query.getParcelaId())
                .sensores(sensores)
                .resumenHoy(resumenHoy)
                .build();
    }
}