package es.upv.ditmar.agricloud.telemetry.infrastructure.persistence;

import es.upv.ditmar.agricloud.telemetry.domain.model.DailySummary;
import es.upv.ditmar.agricloud.telemetry.domain.port.DailySummaryRepository;
import es.upv.ditmar.agricloud.telemetry.infrastructure.persistence.mapper.DailySummaryMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class TimescaleDailySummaryRepository implements DailySummaryRepository {

    private final DailySummaryJpaRepository dailySummaryJpaRepository;
    private final DailySummaryMapper dailySummaryMapper;

    @Override
    public void save(DailySummary summary) {
        dailySummaryJpaRepository.save(dailySummaryMapper.toJpa(summary));
    }
}