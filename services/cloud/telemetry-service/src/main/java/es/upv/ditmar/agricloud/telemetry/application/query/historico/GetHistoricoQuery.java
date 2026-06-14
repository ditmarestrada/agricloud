package es.upv.ditmar.agricloud.telemetry.application.query.historico;

import es.upv.ditmar.agricloud.telemetry.application.dto.HistoricoDto;
import es.upv.ditmar.agricloud.telemetry.application.query.Query;
import es.upv.ditmar.agricloud.telemetry.domain.model.TipoLectura;
import lombok.Value;

import java.time.Instant;

@Value
public class GetHistoricoQuery implements Query<HistoricoDto> {
    String tenantId;
    String deviceId;
    TipoLectura tipo;
    Instant desde;
    Instant hasta;
    int limite;
}
