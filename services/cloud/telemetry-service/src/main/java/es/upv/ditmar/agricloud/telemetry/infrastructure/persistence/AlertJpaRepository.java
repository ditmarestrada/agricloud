package es.upv.ditmar.agricloud.telemetry.infrastructure.persistence;

import es.upv.ditmar.agricloud.telemetry.application.dto.AlertDto;
import es.upv.ditmar.agricloud.telemetry.domain.model.TipoSensor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Optional;

public interface AlertJpaRepository extends JpaRepository<AlertJpaEntity, String> {
    // Para escritura — save() ya viene de JpaRepository ✅

    // Para queries de lectura — devuelve DTO directamente
    @Query("""
            SELECT new es.upv.ditmar.agricloud.telemetry.application.dto.AlertDto(
                a.id, a.tenantId, a.fincaId, a.parcelaId, a.deviceId,
                a.tipoSensor, a.valor, a.unidad, a.confianza,
                a.accionTomada, a.occurredAt, a.receivedAt)
            FROM AlertJpaEntity a
            WHERE a.tenantId = :tenantId
            AND (:parcelaId IS NULL OR a.parcelaId = :parcelaId)
            AND (:deviceId IS NULL OR a.deviceId = :deviceId)
            AND (:tipoSensor IS NULL OR a.tipoSensor = :tipoSensor)
            AND (:desde IS NULL OR a.occurredAt >= :desde)
            AND (:hasta IS NULL OR a.occurredAt <= :hasta)
            ORDER BY a.occurredAt DESC
            """)
    Page<AlertDto> findByFilters(
            @Param("tenantId") String tenantId,
            @Param("parcelaId") String parcelaId,
            @Param("deviceId") String deviceId,
            @Param("tipoSensor") TipoSensor tipoSensor,
            @Param("desde") Instant desde,
            @Param("hasta") Instant hasta,
            Pageable pageable);

    @Query("""
            SELECT new es.upv.ditmar.agricloud.telemetry.application.dto.AlertDto(
                a.id, a.tenantId, a.fincaId, a.parcelaId, a.deviceId,
                a.tipoSensor, a.valor, a.unidad, a.confianza,
                a.accionTomada, a.occurredAt, a.receivedAt)
            FROM AlertJpaEntity a
            WHERE a.tenantId = :tenantId
            AND a.deviceId = :deviceId
            ORDER BY a.occurredAt DESC
            """)
    Optional<AlertDto> findLatestByDevice(
            @Param("tenantId") String tenantId,
            @Param("deviceId") String deviceId,
            Pageable pageable);
}