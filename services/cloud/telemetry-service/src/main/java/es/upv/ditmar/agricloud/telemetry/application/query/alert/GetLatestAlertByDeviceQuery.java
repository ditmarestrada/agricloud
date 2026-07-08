package es.upv.ditmar.agricloud.telemetry.application.query.alert;

import es.upv.ditmar.agricloud.telemetry.application.dto.AlertDto;
import es.upv.ditmar.agricloud.telemetry.application.query.Query;
import lombok.Value;

import java.util.Optional;

@Value
public class GetLatestAlertByDeviceQuery implements Query<Optional<AlertDto>> {
    String tenantId;
    String deviceId;
}