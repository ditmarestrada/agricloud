package es.upv.ditmar.agricloud.edge.sync.repository;

import es.upv.ditmar.agricloud.edge.sync.model.EdgeAlert;
import es.upv.ditmar.agricloud.edge.sync.model.SyncEstado;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface EdgeAlertRepository extends JpaRepository<EdgeAlert, String> {

    List<EdgeAlert> findBySyncEstadoOrderByOccurredAtAsc(SyncEstado syncEstado);

    long countBySyncEstado(SyncEstado syncEstado);

    @Modifying
    @Query("UPDATE EdgeAlert a SET a.syncEstado = 'SINCRONIZADO' WHERE a.id IN :ids")
    int markAsSynced(@Param("ids") List<String> ids);
}