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

    interface DailySummaryProjection {
        String getTenantId();
        String getFincaId();
        String getParcelaId();
        Double getHumedadMedia();
        Double getTemperaturaMedia();
        Integer getLecturasRecibidas();
    }

    List<HourlyAggregate> findBySyncEstadoOrderByPeriodStartAsc(SyncEstado syncEstado);

    List<HourlyAggregate> findByParcelaIdAndTipoSensor(String parcelaId, TipoSensor tipoSensor);

    @Modifying
    @Query("UPDATE HourlyAggregate h SET h.syncEstado = 'SINCRONIZADO' WHERE h.id IN :ids")
    int markAsSynced(@Param("ids") List<String> ids);

    @Query("""
            SELECT
                h.tenantId as tenantId,
                h.fincaId as fincaId,
                h.parcelaId as parcelaId,
                AVG(CASE WHEN h.tipoSensor = 'HUMEDAD_SUELO' THEN h.valorMedio END) as humedadMedia,
                AVG(CASE WHEN h.tipoSensor = 'TEMPERATURA' THEN h.valorMedio END) as temperaturaMedia,
                SUM(h.numLecturas) as lecturasRecibidas
            FROM HourlyAggregate h
            WHERE h.periodStart >= :desde
            AND h.periodStart < :hasta
            GROUP BY h.tenantId, h.fincaId, h.parcelaId
            """)
    List<DailySummaryProjection> calcularResumenDiario(
            @Param("desde") Instant desde,
            @Param("hasta") Instant hasta);
}