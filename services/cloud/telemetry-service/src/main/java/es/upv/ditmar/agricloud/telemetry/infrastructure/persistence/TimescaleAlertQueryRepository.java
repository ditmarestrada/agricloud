package es.upv.ditmar.agricloud.telemetry.infrastructure.persistence;

import es.upv.ditmar.agricloud.telemetry.application.dto.AlertDto;
import es.upv.ditmar.agricloud.telemetry.application.port.AlertQueryRepository;
import es.upv.ditmar.agricloud.telemetry.domain.model.TipoSensor;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.Optional;

@Repository
@RequiredArgsConstructor
public class TimescaleAlertQueryRepository implements AlertQueryRepository {

    private final AlertJpaRepository alertJpaRepository;

    @Override
    public Page<AlertDto> findByFilters(String tenantId, String parcelaId,
                                        String deviceId, TipoSensor tipoSensor,
                                        Instant desde, Instant hasta,
                                        Pageable pageable) {
        return alertJpaRepository.findByFilters(
                tenantId, parcelaId, deviceId, tipoSensor, desde, hasta, pageable);
    }

    @Override
    public Optional<AlertDto> findLatestByDevice(String tenantId, String deviceId) {
        return alertJpaRepository.findLatestByDevice(
                tenantId, deviceId, PageRequest.of(0, 1));
    }
}