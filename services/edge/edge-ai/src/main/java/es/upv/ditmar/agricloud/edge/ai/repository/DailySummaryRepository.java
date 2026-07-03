package es.upv.ditmar.agricloud.edge.ai.repository;

import es.upv.ditmar.agricloud.edge.ai.model.DailySummary;
import es.upv.ditmar.agricloud.edge.ai.model.SyncEstado;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface DailySummaryRepository extends JpaRepository<DailySummary, String> {

    List<DailySummary> findBySyncEstadoOrderByDayStartAsc(SyncEstado syncEstado);

    @Modifying
    @Query("UPDATE DailySummary d SET d.syncEstado = 'SINCRONIZADO' WHERE d.id IN :ids")
    int markAsSynced(@Param("ids") List<String> ids);
}