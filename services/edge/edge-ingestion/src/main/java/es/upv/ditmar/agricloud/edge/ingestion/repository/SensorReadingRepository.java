package es.upv.ditmar.agricloud.edge.ingestion.repository;

import es.upv.ditmar.agricloud.edge.ingestion.model.SensorReading;
import es.upv.ditmar.agricloud.edge.ingestion.model.SyncEstado;
import es.upv.ditmar.agricloud.edge.ingestion.model.TipoSensor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface SensorReadingRepository extends JpaRepository<SensorReading, String> {

    @Query("""
            SELECT r FROM SensorReading r
            WHERE (:parcelaId IS NULL OR r.parcelaId = :parcelaId)
            AND (:deviceId IS NULL OR r.deviceId = :deviceId)
            AND (:tipoSensor IS NULL OR r.tipoSensor = :tipoSensor)
            AND (:syncEstado IS NULL OR r.syncEstado = :syncEstado)
            AND (:desde IS NULL OR r.occurredAt >= :desde)
            AND (:hasta IS NULL OR r.occurredAt <= :hasta)
            ORDER BY r.occurredAt DESC
            """)
    Page<SensorReading> findByFilters(
            @Param("parcelaId") String parcelaId,
            @Param("deviceId") String deviceId,
            @Param("tipoSensor") TipoSensor tipoSensor,
            @Param("syncEstado") SyncEstado syncEstado,
            @Param("desde") Instant desde,
            @Param("hasta") Instant hasta,
            Pageable pageable
    );

    List<SensorReading> findBySyncEstadoOrderByOccurredAtAsc(SyncEstado syncEstado);

    @Modifying
    @Query("UPDATE SensorReading r SET r.syncEstado = 'SINCRONIZADO' WHERE r.id IN :ids")
    int markAsSynced(@Param("ids") List<String> ids);

    Optional<SensorReading> findTopByOrderByOccurredAtDesc();

    long countBySyncEstado(SyncEstado syncEstado);

    long countByTipoSensor(TipoSensor tipoSensor);
}