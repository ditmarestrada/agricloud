package es.upv.ditmar.agricloud.telemetry.domain.port;

import es.upv.ditmar.agricloud.telemetry.application.dto.HistoricoDto;
import es.upv.ditmar.agricloud.telemetry.application.dto.UltimoValorDto;
import es.upv.ditmar.agricloud.telemetry.domain.model.LecturaSensor;
import es.upv.ditmar.agricloud.telemetry.domain.model.TipoLectura;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface LecturaRepository {
    void save(LecturaSensor lectura);
    Optional<UltimoValorDto> findUltimoValor(String tenantId, String deviceId, TipoLectura tipo);
    HistoricoDto findHistorico(String tenantId, String deviceId, TipoLectura tipo, Instant desde, Instant hasta, int limite);
    List<UltimoValorDto> findResumenParcela(String tenantId, String parcelaId);
}
