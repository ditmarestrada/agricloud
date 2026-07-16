package es.upv.ditmar.agricloud.telemetry.infrastructure.persistence;

import es.upv.ditmar.agricloud.telemetry.domain.model.LecturaEdgeAlert;
import es.upv.ditmar.agricloud.telemetry.domain.port.AlertEdgeRepository;
import es.upv.ditmar.agricloud.telemetry.infrastructure.persistence.mapper.AlertEdgeMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class TimescaleAlertEdgeRepository implements AlertEdgeRepository {

    private final AlertEdgeJpaRepository alertEdgeJpaRepository;
    private final AlertEdgeMapper alertEdgeMapper;

    @Override
    public void save(LecturaEdgeAlert alert) {
        alertEdgeJpaRepository.save(alertEdgeMapper.toJpa(alert));
    }
}