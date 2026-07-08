package es.upv.ditmar.agricloud.telemetry.application.query.hourly;

import es.upv.ditmar.agricloud.telemetry.application.dto.ParcelaSummaryDto;
import es.upv.ditmar.agricloud.telemetry.application.query.Query;
import lombok.Value;

@Value
public class GetLatestHourlyByParcelaQuery implements Query<ParcelaSummaryDto> {
    String tenantId;
    String parcelaId;
}