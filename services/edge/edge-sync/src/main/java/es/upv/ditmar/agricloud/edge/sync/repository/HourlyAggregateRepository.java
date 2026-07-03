package es.upv.ditmar.agricloud.edge.sync.repository;

import es.upv.ditmar.agricloud.edge.sync.model.HourlyAggregate;
import es.upv.ditmar.agricloud.edge.sync.model.SyncEstado;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface HourlyAggregateRepository extends JpaRepository<HourlyAggregate, String> {

    List<HourlyAggregate> findBySyncEstadoOrderByPeriodStartAsc(SyncEstado syncEstado);

    long countBySyncEstado(SyncEstado syncEstado);

    @Modifying
    @Query("UPDATE HourlyAggregate h SET h.syncEstado = 'SINCRONIZADO' WHERE h.id IN :ids")
    int markAsSynced(@Param("ids") List<String> ids);
}