package es.upv.ditmar.agricloud.telemetry.application.query.alert;

import es.upv.ditmar.agricloud.telemetry.application.dto.AlertEdgeDto;
import es.upv.ditmar.agricloud.telemetry.application.query.Query;
import lombok.Value;

import java.util.Optional;

@Value
public class GetLatestAlertByDeviceQuery implements Query<Optional<AlertEdgeDto>> {
    String tenantId;
    String deviceId;
}