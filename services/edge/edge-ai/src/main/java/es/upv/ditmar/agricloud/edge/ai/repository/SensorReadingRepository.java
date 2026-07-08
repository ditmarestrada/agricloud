package es.upv.ditmar.agricloud.edge.ai.repository;

import es.upv.ditmar.agricloud.edge.ai.model.SensorReading;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;

public interface SensorReadingRepository extends JpaRepository<SensorReading, String> {

    interface HourlyProjection {
        String getTenantId();
        String getFincaId();
        String getParcelaId();
        String getTipoSensor();
        String getUnidad();
        Double getValorMedio();
        Double getValorMinimo();
        Double getValorMaximo();
        Integer getNumLecturas();
        Instant getPeriodStart();
    }

    boolean existsByAgregadoFalseAndOccurredAtBefore(Instant antes);

    @Query("""
        SELECT DISTINCT s.id FROM SensorReading s
        WHERE s.agregado = false
        AND s.occurredAt < :hasta
        """)
    List<String> findIdsNoAgregados(@Param("hasta") Instant hasta);

    @Query("""
        SELECT
            s.tenantId as tenantId,
            s.fincaId as fincaId,
            s.parcelaId as parcelaId,
            CAST(s.tipoSensor as string) as tipoSensor,
            s.unidad as unidad,
            AVG(s.valor) as valorMedio,
            MIN(s.valor) as valorMinimo,
            MAX(s.valor) as valorMaximo,
            COUNT(s) as numLecturas,
            MIN(s.occurredAt) as periodStart
        FROM SensorReading s
        WHERE s.agregado = false
        AND s.occurredAt >= :desde
        AND s.occurredAt < :hasta
        GROUP BY s.tenantId, s.fincaId, s.parcelaId, s.tipoSensor, s.unidad
        """)
    List<HourlyProjection> calcularAgregadoDesdeDB(
            @Param("desde") Instant desde,
            @Param("hasta") Instant hasta);

    @Modifying
    @Query("UPDATE SensorReading s SET s.agregado = true WHERE s.id IN :ids")
    int markAsAgregado(@Param("ids") List<String> ids);
}