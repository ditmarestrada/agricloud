package es.upv.ditmar.agricloud.telemetry.infrastructure.persistence;

import es.upv.ditmar.agricloud.telemetry.domain.model.TipoLectura;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface LecturaJpaRepository extends JpaRepository<LecturaEntity, String> {

    @Query(value = """
            SELECT DISTINCT ON (tipo) *
            FROM lecturas_sensor
            WHERE tenant_id = :tenantId
              AND device_id = :deviceId
              AND (:tipo IS NULL OR tipo::text = :tipo)
            ORDER BY tipo, timestamp DESC
            LIMIT 1
            -- sin LIMIT 1 cuando tipo es null
            """, nativeQuery = true)
    Optional<LecturaEntity> findUltimoValor(
            @Param("tenantId") String tenantId,
            @Param("deviceId") String deviceId,
            @Param("tipo") String tipo
    );

    @Query(value = """
            SELECT *
            FROM lecturas_sensor
            WHERE tenant_id = :tenantId
              AND device_id = :deviceId
              AND tipo = :tipo
              AND timestamp BETWEEN :desde AND :hasta
            ORDER BY timestamp DESC
            LIMIT :limite
            """, nativeQuery = true)
    List<LecturaEntity> findHistorico(
            @Param("tenantId") String tenantId,
            @Param("deviceId") String deviceId,
            @Param("tipo") String tipo,
            @Param("desde") Instant desde,
            @Param("hasta") Instant hasta,
            @Param("limite") int limite
    );

    @Query(value = """
            SELECT DISTINCT ON (device_id, tipo) *
            FROM lecturas_sensor
            WHERE tenant_id = :tenantId
              AND parcela_id = :parcelaId
            ORDER BY device_id, tipo, timestamp DESC
            """, nativeQuery = true)
    List<LecturaEntity> findResumenParcela(
            @Param("tenantId") String tenantId,
            @Param("parcelaId") String parcelaId
    );
}
