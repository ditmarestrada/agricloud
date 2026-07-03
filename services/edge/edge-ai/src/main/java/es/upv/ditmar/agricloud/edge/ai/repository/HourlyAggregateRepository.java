package es.upv.ditmar.agricloud.edge.ai.repository;

import es.upv.ditmar.agricloud.edge.ai.model.HourlyAggregate;
import es.upv.ditmar.agricloud.edge.ai.model.SyncEstado;
import es.upv.ditmar.agricloud.edge.ai.model.TipoSensor;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;

public interface HourlyAggregateRepository extends JpaRepository<HourlyAggregate, String> {

    List<HourlyAggregate> findBySyncEstadoOrderByPeriodStartAsc(SyncEstado syncEstado);

    List<HourlyAggregate> findByParcelaIdAndTipoSensor(String parcelaId, TipoSensor tipoSensor);

    List<HourlyAggregate> findByParcelaIdAndPeriodStartBetween(
            String parcelaId, Instant desde, Instant hasta);

    @Modifying
    @Query("UPDATE HourlyAggregate h SET h.syncEstado = 'SINCRONIZADO' WHERE h.id IN :ids")
    int markAsSynced(@Param("ids") List<String> ids);

    @Query("""
            SELECT AVG(h.valorMedio) FROM HourlyAggregate h
            WHERE h.parcelaId = :parcelaId
            AND h.tipoSensor = :tipoSensor
            AND h.periodStart >= :desde
            AND h.periodStart < :hasta
            """)
    Double calcularMediaDelDia(
            @Param("parcelaId") String parcelaId,
            @Param("tipoSensor") TipoSensor tipoSensor,
            @Param("desde") Instant desde,
            @Param("hasta") Instant hasta
    );

    @Query("""
            SELECT SUM(h.numLecturas) FROM HourlyAggregate h
            WHERE h.parcelaId = :parcelaId
            AND h.periodStart >= :desde
            AND h.periodStart < :hasta
            """)
    Integer sumarLecturasDelDia(
            @Param("parcelaId") String parcelaId,
            @Param("desde") Instant desde,
            @Param("hasta") Instant hasta
    );
}