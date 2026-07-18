package es.upv.ditmar.agricloud.telemetry.infrastructure.persistence;

import es.upv.ditmar.agricloud.telemetry.application.dto.DailySummaryDto;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;

public interface DailySummaryJpaRepository extends JpaRepository<DailySummaryJpaEntity, String> {

    @Query("""
            SELECT new es.upv.ditmar.agricloud.telemetry.application.dto.DailySummaryDto(
                d.id, d.tenantId, d.fincaId, d.parcelaId, d.dayStart,
                d.humedadMedia, d.temperaturaMedia, d.lecturasRecibidas,
                d.alertasCriticas, d.riegosNormales, d.riegosUrgentes,
                d.receivedAt)
            FROM DailySummaryJpaEntity d
            WHERE d.tenantId = :tenantId
            AND d.parcelaId = :parcelaId
            AND d.receivedAt >= COALESCE(:desde, d.receivedAt)
            AND d.receivedAt <= COALESCE(:hasta, d.receivedAt)
            ORDER BY d.dayStart DESC
            """)
    Page<DailySummaryDto> findByParcela(
            @Param("tenantId") String tenantId,
            @Param("parcelaId") String parcelaId,
            @Param("desde") Instant desde,
            @Param("hasta") Instant hasta,
            Pageable pageable);

    @Query("""
            SELECT new es.upv.ditmar.agricloud.telemetry.application.dto.DailySummaryDto(
                d.id, d.tenantId, d.fincaId, d.parcelaId, d.dayStart,
                d.humedadMedia, d.temperaturaMedia, d.lecturasRecibidas,
                d.alertasCriticas, d.riegosNormales, d.riegosUrgentes,
                d.receivedAt)
            FROM DailySummaryJpaEntity d
            WHERE d.tenantId = :tenantId
            AND d.parcelaId = :parcelaId
            ORDER BY d.dayStart DESC
            """)
    List<DailySummaryDto> findLatestByParcela(
            @Param("tenantId") String tenantId,
            @Param("parcelaId") String parcelaId,
            Pageable pageable);

}