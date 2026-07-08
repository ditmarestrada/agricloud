package es.upv.ditmar.agricloud.telemetry.infrastructure.persistence;

import es.upv.ditmar.agricloud.telemetry.application.dto.HourlyAggregateHistoryDto;
import es.upv.ditmar.agricloud.telemetry.application.dto.LatestHourlyDto;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;

public interface HourlyAggregateJpaRepository extends JpaRepository<HourlyAggregateJpaEntity, String> {

    @Query("""
            SELECT new es.upv.ditmar.agricloud.telemetry.application.dto.HourlyAggregateHistoryDto.HourlyDataPoint(
                h.periodStart, h.valorMedio, h.valorMinimo, h.valorMaximo, h.numLecturas, h.unidad)
            FROM HourlyAggregateJpaEntity h
            WHERE h.tenantId = :tenantId
            AND h.parcelaId = :parcelaId
            AND h.tipoSensor = :tipoSensor
            AND h.periodStart >= :desde
            AND h.periodStart <= :hasta
            ORDER BY h.periodStart ASC
            """)
    List<HourlyAggregateHistoryDto.HourlyDataPoint> findHistory(
            @Param("tenantId") String tenantId,
            @Param("parcelaId") String parcelaId,
            @Param("tipoSensor") String tipoSensor,
            @Param("desde") Instant desde,
            @Param("hasta") Instant hasta);

    @Query("""
            SELECT new es.upv.ditmar.agricloud.telemetry.application.dto.LatestHourlyDto(
                h.parcelaId, h.tipoSensor, h.unidad,
                h.valorMedio, h.valorMinimo, h.valorMaximo,
                h.periodStart, h.receivedAt)
            FROM HourlyAggregateJpaEntity h
            WHERE h.tenantId = :tenantId
            AND h.parcelaId = :parcelaId
            AND h.periodStart = (
                SELECT MAX(h2.periodStart)
                FROM HourlyAggregateJpaEntity h2
                WHERE h2.tenantId = :tenantId
                AND h2.parcelaId = :parcelaId
                AND h2.tipoSensor = h.tipoSensor)
            """)
    List<LatestHourlyDto> findLatestByParcela(
            @Param("tenantId") String tenantId,
            @Param("parcelaId") String parcelaId);
    
}
