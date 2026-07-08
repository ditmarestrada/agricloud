package es.upv.ditmar.agricloud.telemetry.infrastructure.persistence;

import es.upv.ditmar.agricloud.telemetry.domain.model.LecturaAlert;
import es.upv.ditmar.agricloud.telemetry.domain.port.AlertRepository;
import es.upv.ditmar.agricloud.telemetry.infrastructure.persistence.mapper.AlertMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class TimescaleAlertRepository implements AlertRepository {

    private final AlertJpaRepository alertJpaRepository;
    private final AlertMapper alertMapper;

    @Override
    public void save(LecturaAlert alert) {
        alertJpaRepository.save(alertMapper.toJpa(alert));
    }
}