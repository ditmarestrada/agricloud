package es.upv.ditmar.agricloud.telemetry.application.port;

import es.upv.ditmar.agricloud.telemetry.application.dto.DailySummaryDto;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.time.Instant;
import java.util.Optional;

public interface DailySummaryQueryRepository {

    Page<DailySummaryDto> findByParcela(
            String tenantId, String parcelaId,
            Instant desde, Instant hasta, Pageable pageable);

    Optional<DailySummaryDto> findLatestByParcela(String tenantId, String parcelaId);
}