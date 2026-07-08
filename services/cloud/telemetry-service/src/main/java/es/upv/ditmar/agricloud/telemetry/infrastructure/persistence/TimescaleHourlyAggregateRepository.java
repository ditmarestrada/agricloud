package es.upv.ditmar.agricloud.telemetry.infrastructure.persistence;

import es.upv.ditmar.agricloud.telemetry.domain.model.HourlyAggregate;
import es.upv.ditmar.agricloud.telemetry.domain.port.HourlyAggregateRepository;
import es.upv.ditmar.agricloud.telemetry.infrastructure.persistence.mapper.HourlyAggregateMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class TimescaleHourlyAggregateRepository implements HourlyAggregateRepository {

    private final HourlyAggregateJpaRepository hourlyAggregateJpaRepository;
    private final HourlyAggregateMapper hourlyAggregateMapper;

    @Override
    public void save(HourlyAggregate aggregate) {
        hourlyAggregateJpaRepository.save(hourlyAggregateMapper.toJpa(aggregate));
    }
}