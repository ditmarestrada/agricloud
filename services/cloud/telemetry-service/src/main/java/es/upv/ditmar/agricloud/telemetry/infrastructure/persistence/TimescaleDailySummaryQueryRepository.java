package es.upv.ditmar.agricloud.telemetry.infrastructure.persistence;

import es.upv.ditmar.agricloud.telemetry.application.dto.DailySummaryDto;
import es.upv.ditmar.agricloud.telemetry.application.port.DailySummaryQueryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.Optional;

@Repository
@RequiredArgsConstructor
public class TimescaleDailySummaryQueryRepository implements DailySummaryQueryRepository {

    private final DailySummaryJpaRepository dailySummaryJpaRepository;

    @Override
    public Page<DailySummaryDto> findByParcela(String tenantId, String parcelaId,
                                               Instant desde, Instant hasta,
                                               Pageable pageable) {
        return dailySummaryJpaRepository.findByParcela(
                tenantId, parcelaId, desde, hasta, pageable);
    }

    @Override
    public Optional<DailySummaryDto> findLatestByParcela(String tenantId, String parcelaId) {
        return dailySummaryJpaRepository.findLatestByParcela(
                tenantId, parcelaId, PageRequest.of(0, 1));
    }
}