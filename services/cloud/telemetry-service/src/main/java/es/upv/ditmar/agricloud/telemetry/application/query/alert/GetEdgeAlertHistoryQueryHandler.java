package es.upv.ditmar.agricloud.telemetry.application.query.alert;

import es.upv.ditmar.agricloud.telemetry.application.dto.AlertEdgeDto;
import es.upv.ditmar.agricloud.telemetry.application.query.QueryHandler;
import es.upv.ditmar.agricloud.telemetry.application.port.AlertQueryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class GetEdgeAlertHistoryQueryHandler
        implements QueryHandler<GetEdgeAlertHistoryQuery, Page<AlertEdgeDto>> {

    private final AlertQueryRepository alertQueryRepository;

    @Override
    public Page<AlertEdgeDto> handle(GetEdgeAlertHistoryQuery query) {
        return alertQueryRepository.findByFilters(
                query.getTenantId(),
                query.getParcelaId(),
                query.getDeviceId(),
                query.getTipoSensor(),
                query.getDesde(),
                query.getHasta(),
                PageRequest.of(query.getPage(), query.getSize()));
    }
}