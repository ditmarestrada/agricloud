package es.upv.ditmar.agricloud.telemetry.application.query.alert;

import es.upv.ditmar.agricloud.telemetry.application.dto.AlertDto;
import es.upv.ditmar.agricloud.telemetry.application.query.QueryHandler;
import es.upv.ditmar.agricloud.telemetry.application.port.AlertQueryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
@RequiredArgsConstructor
public class GetLatestAlertByDeviceQueryHandler
        implements QueryHandler<GetLatestAlertByDeviceQuery, Optional<AlertDto>> {

    private final AlertQueryRepository alertQueryRepository;

    @Override
    public Optional<AlertDto> handle(GetLatestAlertByDeviceQuery query) {
        return alertQueryRepository.findLatestByDevice(
                query.getTenantId(),
                query.getDeviceId());
    }
}