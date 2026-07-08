package es.upv.ditmar.agricloud.telemetry.infrastructure.persistence;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Entity
@Table(name = "hourly_aggregates")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class HourlyAggregateJpaEntity {

    @Id
    @Column(name = "id", updatable = false, nullable = false)
    private String id;

    @Column(name = "tenant_id", nullable = false)
    private String tenantId;

    @Column(name = "finca_id", nullable = false)
    private String fincaId;

    @Column(name = "parcela_id", nullable = false)
    private String parcelaId;

    @Column(name = "tipo_sensor", nullable = false)
    private String tipoSensor;

    @Column(name = "period_start", nullable = false)
    private Instant periodStart;

    @Column(name = "valor_medio", nullable = false)
    private Double valorMedio;

    @Column(name = "valor_minimo", nullable = false)
    private Double valorMinimo;

    @Column(name = "valor_maximo", nullable = false)
    private Double valorMaximo;

    @Column(name = "num_lecturas", nullable = false)
    private Integer numLecturas;

    @Column(name = "unidad", nullable = false)
    private String unidad;

    @Column(name = "received_at", nullable = false)
    private Instant receivedAt;
}