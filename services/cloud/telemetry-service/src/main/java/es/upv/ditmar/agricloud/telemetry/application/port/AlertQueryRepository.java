package es.upv.ditmar.agricloud.telemetry.application.port;

import es.upv.ditmar.agricloud.telemetry.application.dto.AlertDto;
import es.upv.ditmar.agricloud.telemetry.domain.model.TipoSensor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.time.Instant;
import java.util.Optional;

public interface AlertQueryRepository {

    Page<AlertDto> findByFilters(
            String tenantId, String parcelaId, String deviceId,
            TipoSensor tipoSensor, Instant desde, Instant hasta,
            Pageable pageable);

    Optional<AlertDto> findLatestByDevice(String tenantId, String deviceId);
}