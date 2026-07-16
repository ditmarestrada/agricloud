package es.upv.ditmar.agricloud.telemetry.application.query.alert;

import es.upv.ditmar.agricloud.telemetry.application.dto.AlertEdgeDto;
import es.upv.ditmar.agricloud.telemetry.application.query.QueryHandler;
import es.upv.ditmar.agricloud.telemetry.application.port.AlertQueryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
@RequiredArgsConstructor
public class GetLatestAlertByDeviceQueryHandler
        implements QueryHandler<GetLatestAlertByDeviceQuery, Optional<AlertEdgeDto>> {

    private final AlertQueryRepository alertQueryRepository;

    @Override
    public Optional<AlertEdgeDto> handle(GetLatestAlertByDeviceQuery query) {
        return alertQueryRepository.findLatestByDevice(
                query.getTenantId(),
                query.getDeviceId());
    }
}