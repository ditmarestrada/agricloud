package es.upv.ditmar.agricloud.telemetry.application.query.ultimovalor;

import es.upv.ditmar.agricloud.telemetry.application.dto.UltimoValorDto;
import es.upv.ditmar.agricloud.telemetry.application.query.Query;
import es.upv.ditmar.agricloud.telemetry.domain.model.TipoLectura;
import lombok.Value;

import java.util.Optional;

@Value
public class GetUltimoValorQuery implements Query<Optional<UltimoValorDto>> {
    String tenantId;
    String deviceId;
    TipoLectura tipo;
}
