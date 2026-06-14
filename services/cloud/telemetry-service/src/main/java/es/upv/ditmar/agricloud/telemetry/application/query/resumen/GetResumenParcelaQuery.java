package es.upv.ditmar.agricloud.telemetry.application.query.resumen;

import es.upv.ditmar.agricloud.telemetry.application.dto.ResumenParcelaDto;
import es.upv.ditmar.agricloud.telemetry.application.query.Query;
import lombok.Value;

@Value
public class GetResumenParcelaQuery implements Query<ResumenParcelaDto> {
    String tenantId;
    String parcelaId;
}
