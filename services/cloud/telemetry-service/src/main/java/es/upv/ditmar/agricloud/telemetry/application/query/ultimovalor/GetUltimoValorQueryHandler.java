package es.upv.ditmar.agricloud.telemetry.application.query.ultimovalor;

import es.upv.ditmar.agricloud.telemetry.application.dto.UltimoValorDto;
import es.upv.ditmar.agricloud.telemetry.application.query.QueryHandler;
import es.upv.ditmar.agricloud.telemetry.domain.port.LecturaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
@RequiredArgsConstructor
public class GetUltimoValorQueryHandler implements QueryHandler<GetUltimoValorQuery, Optional<UltimoValorDto>> {

    private final LecturaRepository lecturaRepository;

    @Override
    public Optional<UltimoValorDto> handle(GetUltimoValorQuery query) {
        return lecturaRepository.findUltimoValor(query.getTenantId(), query.getDeviceId(), query.getTipo());
    }
}
