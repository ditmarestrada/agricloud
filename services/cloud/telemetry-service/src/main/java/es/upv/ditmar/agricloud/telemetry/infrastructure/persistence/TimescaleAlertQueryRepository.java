package es.upv.ditmar.agricloud.telemetry.infrastructure.persistence;

import es.upv.ditmar.agricloud.telemetry.application.dto.AlertEdgeDto;
import es.upv.ditmar.agricloud.telemetry.application.port.AlertQueryRepository;
import es.upv.ditmar.agricloud.telemetry.domain.model.TipoSensor;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Repository
@RequiredArgsConstructor
public class TimescaleAlertQueryRepository implements AlertQueryRepository {

    private final AlertEdgeJpaRepository alertEdgeJpaRepository;

    @Override
    public Page<AlertEdgeDto> findByFilters(String tenantId, String parcelaId,
                                            String deviceId, TipoSensor tipoSensor,
                                            Instant desde, Instant hasta,
                                            Pageable pageable) {
        return alertEdgeJpaRepository.findByFilters(
                tenantId, parcelaId, deviceId, tipoSensor, desde, hasta, pageable);
    }

    @Override
    public Optional<AlertEdgeDto> findLatestByDevice(String tenantId, String deviceId) {
        List<AlertEdgeDto> results = alertEdgeJpaRepository.findLatestByDevice(
                tenantId, deviceId, PageRequest.of(0, 1));
        return results.isEmpty() ? Optional.empty() : Optional.of(results.get(0));
    }
}