package es.upv.ditmar.agricloud.edge.sync.repository;

import es.upv.ditmar.agricloud.edge.sync.model.SyncLog;
import es.upv.ditmar.agricloud.edge.sync.model.SyncLogEstado;
import es.upv.ditmar.agricloud.edge.sync.model.TipoSync;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface SyncLogRepository extends JpaRepository<SyncLog, String> {

    @Query("""
            SELECT s FROM SyncLog s
            WHERE (:tipoSync IS NULL OR s.tipoSync = :tipoSync)
            AND (:estado IS NULL OR s.estado = :estado)
            ORDER BY s.startedAt DESC
            """)
    Page<SyncLog> findByFilters(
            @Param("tipoSync") TipoSync tipoSync,
            @Param("estado") SyncLogEstado estado,
            Pageable pageable
    );

    Optional<SyncLog> findTopByTipoSyncAndEstadoOrderByFinishedAtDesc(
            TipoSync tipoSync, SyncLogEstado estado);
}