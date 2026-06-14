package es.upv.ditmar.agricloud.telemetry.application.query.historico;

import es.upv.ditmar.agricloud.telemetry.application.dto.HistoricoDto;
import es.upv.ditmar.agricloud.telemetry.application.query.QueryHandler;
import es.upv.ditmar.agricloud.telemetry.domain.port.LecturaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class GetHistoricoQueryHandler implements QueryHandler<GetHistoricoQuery, HistoricoDto> {

    private final LecturaRepository lecturaRepository;

    @Override
    public HistoricoDto handle(GetHistoricoQuery query) {
        return lecturaRepository.findHistorico(
                query.getTenantId(),
                query.getDeviceId(),
                query.getTipo(),
                query.getDesde(),
                query.getHasta(),
                Math.min(query.getLimite(), 1000)
        );
    }
}
