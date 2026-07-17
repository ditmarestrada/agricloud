package es.upv.ditmar.agricloud.alert.repository;

import es.upv.ditmar.agricloud.alert.model.Alert;
import es.upv.ditmar.agricloud.alert.model.AlertType;
import es.upv.ditmar.agricloud.alert.model.EstadoAlerta;
import es.upv.ditmar.agricloud.alert.model.Severidad;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Optional;

public interface AlertRepository extends JpaRepository<Alert, String> {

    @Query("""
            SELECT a FROM Alert a
            WHERE a.tenantId = :tenantId
            AND (a.fincaId IS NOT NULL OR a.fincaId = :fincaId)  
            AND (:parcelaId IS NULL OR a.parcelaId = :parcelaId)
            AND (:deviceId IS NULL OR a.deviceId = :deviceId)
            AND (:severidad IS NULL OR a.severidad = :severidad)
            AND (:estado IS NULL OR a.estado = :estado)                        
            AND a.occurredAt >= COALESCE(:desde, a.occurredAt)
            AND a.occurredAt <= COALESCE(:hasta, a.occurredAt)
            ORDER BY a.createdAt DESC
            """)
    Page<Alert> findByFilters(
            @Param("tenantId") String tenantId,
            @Param("fincaId") String fincaId,
            @Param("parcelaId") String parcelaId,
            @Param("deviceId") String deviceId,
            @Param("severidad") Severidad severidad,
            @Param("estado") EstadoAlerta estado,
            @Param("desde") Instant desde,
            @Param("hasta") Instant hasta,
            Pageable pageable
    );

    Optional<Alert> findByIdAndTenantId(String id, String tenantId);

    boolean existsByDeviceIdAndTipoAlertaAndEstadoAndTenantId(
            String deviceId,
            AlertType tipoAlerta,
            EstadoAlerta estado,
            String tenantId
    );
}