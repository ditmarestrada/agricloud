package es.upv.ditmar.agricloud.telemetry.infrastructure.persistence;

import es.upv.ditmar.agricloud.telemetry.application.dto.HistoricoDto;
import es.upv.ditmar.agricloud.telemetry.application.dto.UltimoValorDto;
import es.upv.ditmar.agricloud.telemetry.domain.model.LecturaSensor;
import es.upv.ditmar.agricloud.telemetry.domain.model.TipoLectura;
import es.upv.ditmar.agricloud.telemetry.domain.port.LecturaRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Slf4j
@Repository
@RequiredArgsConstructor
public class TimescaleLecturaRepository implements LecturaRepository {

    private final LecturaJpaRepository jpaRepository;
    private final LecturaMapper mapper;

    @Override
    public void save(LecturaSensor lectura) {
        jpaRepository.save(mapper.toEntity(lectura));
    }

    @Override
    public Optional<UltimoValorDto> findUltimoValor(String tenantId, String deviceId, TipoLectura tipo) {
        String tipoStr = tipo != null ? tipo.name() : null;
        return jpaRepository.findUltimoValor(tenantId, deviceId, tipoStr)
                .map(mapper::toUltimoValorDto);
    }

    @Override
    public HistoricoDto findHistorico(String tenantId, String deviceId, TipoLectura tipo,
                                      Instant desde, Instant hasta, int limite) {
        List<LecturaEntity> entities = jpaRepository.findHistorico(
                tenantId, deviceId, tipo.name(), desde, hasta, Math.min(limite, 1000));
        return mapper.toHistoricoDto(deviceId, entities);
    }

    @Override
    public List<UltimoValorDto> findResumenParcela(String tenantId, String parcelaId) {
        return jpaRepository.findResumenParcela(tenantId, parcelaId)
                .stream()
                .map(mapper::toUltimoValorDto)
                .toList();
    }
}
