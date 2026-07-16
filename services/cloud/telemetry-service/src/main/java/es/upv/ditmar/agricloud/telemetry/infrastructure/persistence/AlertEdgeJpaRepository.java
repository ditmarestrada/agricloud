package es.upv.ditmar.agricloud.telemetry.infrastructure.persistence;

import es.upv.ditmar.agricloud.telemetry.application.dto.AlertEdgeDto;
import es.upv.ditmar.agricloud.telemetry.domain.model.TipoSensor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;

public interface AlertEdgeJpaRepository extends JpaRepository<AlertEdgeJpaEntity, String> {
    // Para escritura — save() ya viene de JpaRepository ✅

    // Para queries de lectura — devuelve DTO directamente
    @Query("""
            SELECT new es.upv.ditmar.agricloud.telemetry.application.dto.AlertEdgeDto(
                    a.id, a.tenantId, a.fincaId, a.parcelaId, a.deviceId,
                    a.tipoSensor, a.valor, a.unidad, a.tipoAlerta, a.severidad,
                    a.confianza, a.accionTomada, a.duracionMinutos, a.decision,
                    a.occurredAt)
            FROM AlertEdgeJpaEntity a
            WHERE a.tenantId = :tenantId
            AND (:parcelaId IS NULL OR a.parcelaId = :parcelaId)
            AND (:deviceId IS NULL OR a.deviceId = :deviceId)
            AND (:tipoSensor IS NULL OR a.tipoSensor = :tipoSensor)
            AND a.occurredAt >= COALESCE(:desde, a.occurredAt)
            AND a.occurredAt <= COALESCE(:hasta, a.occurredAt)
            ORDER BY a.occurredAt DESC
            """)
    Page<AlertEdgeDto> findByFilters(
            @Param("tenantId") String tenantId,
            @Param("parcelaId") String parcelaId,
            @Param("deviceId") String deviceId,
            @Param("tipoSensor") TipoSensor tipoSensor,
            @Param("desde") Instant desde,
            @Param("hasta") Instant hasta,
            Pageable pageable);

    @Query("""
            SELECT new es.upv.ditmar.agricloud.telemetry.application.dto.AlertEdgeDto(
                    a.id, a.tenantId, a.fincaId, a.parcelaId, a.deviceId,
                    a.tipoSensor, a.valor, a.unidad, a.tipoAlerta, a.severidad,
                    a.confianza, a.accionTomada, a.duracionMinutos, a.decision,
                    a.occurredAt)
            FROM AlertEdgeJpaEntity a
            WHERE a.tenantId = :tenantId
            AND a.deviceId = :deviceId
            ORDER BY a.occurredAt DESC
            """)
    List<AlertEdgeDto> findLatestByDevice(
            @Param("tenantId") String tenantId,
            @Param("deviceId") String deviceId,
            Pageable pageable);
}