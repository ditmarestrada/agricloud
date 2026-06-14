package es.upv.ditmar.agricloud.telemetry.application.query.resumen;

import es.upv.ditmar.agricloud.telemetry.application.dto.ResumenParcelaDto;
import es.upv.ditmar.agricloud.telemetry.application.dto.UltimoValorDto;
import es.upv.ditmar.agricloud.telemetry.application.query.QueryHandler;
import es.upv.ditmar.agricloud.telemetry.domain.port.LecturaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
public class GetResumenParcelaQueryHandler implements QueryHandler<GetResumenParcelaQuery, ResumenParcelaDto> {

    private final LecturaRepository lecturaRepository;

    @Override
    public ResumenParcelaDto handle(GetResumenParcelaQuery query) {
        List<UltimoValorDto> sensores = lecturaRepository.findResumenParcela(
                query.getTenantId(), query.getParcelaId());
        return ResumenParcelaDto.builder()
                .parcelaId(query.getParcelaId())
                .sensores(sensores)
                .build();
    }
}
