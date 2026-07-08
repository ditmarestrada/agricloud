package es.upv.ditmar.agricloud.telemetry.application.query.alert;

import es.upv.ditmar.agricloud.telemetry.application.dto.AlertDto;
import es.upv.ditmar.agricloud.telemetry.application.query.Query;
import es.upv.ditmar.agricloud.telemetry.domain.model.TipoSensor;
import lombok.Value;
import org.springframework.data.domain.Page;

import java.time.Instant;

@Value
public class GetAlertHistoryQuery implements Query<Page<AlertDto>> {
    String tenantId;
    String parcelaId;
    String deviceId;
    TipoSensor tipoSensor;
    Instant desde;
    Instant hasta;
    int page;
    int size;
}