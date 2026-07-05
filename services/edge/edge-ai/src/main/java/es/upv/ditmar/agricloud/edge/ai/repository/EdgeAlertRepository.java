package es.upv.ditmar.agricloud.edge.ai.repository;

import es.upv.ditmar.agricloud.edge.ai.model.EdgeAlert;
import es.upv.ditmar.agricloud.edge.ai.model.SyncEstado;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;

public interface EdgeAlertRepository extends JpaRepository<EdgeAlert, String> {

    interface ParcelaCountProjection {
        String getParcelaId();
        Long getTotal();
    }

    @Query("""
            SELECT a FROM EdgeAlert a
            WHERE (:parcelaId IS NULL OR a.parcelaId = :parcelaId)
            AND (:syncEstado IS NULL OR a.syncEstado = :syncEstado)
            AND (:desde IS NULL OR a.occurredAt >= :desde)
            AND (:hasta IS NULL OR a.occurredAt <= :hasta)
            ORDER BY a.occurredAt DESC
            """)
    Page<EdgeAlert> findByFilters(
            @Param("parcelaId") String parcelaId,
            @Param("syncEstado") SyncEstado syncEstado,
            @Param("desde") Instant desde,
            @Param("hasta") Instant hasta,
            Pageable pageable
    );

    List<EdgeAlert> findBySyncEstadoOrderByOccurredAtAsc(SyncEstado syncEstado);

    @Modifying
    @Query("UPDATE EdgeAlert a SET a.syncEstado = 'SINCRONIZADO' WHERE a.id IN :ids")
    int markAsSynced(@Param("ids") List<String> ids);

    @Query("""
            SELECT a.parcelaId as parcelaId, COUNT(a) as total
            FROM EdgeAlert a
            WHERE a.occurredAt >= :desde
            AND a.occurredAt < :hasta
            GROUP BY a.parcelaId
            """)
    List<ParcelaCountProjection> countAlertasByParcela(
            @Param("desde") Instant desde,
            @Param("hasta") Instant hasta);
}