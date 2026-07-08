package es.upv.ditmar.agricloud.edge.ai.model;

import com.github.f4b6a3.ulid.UlidCreator;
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
public class HourlyAggregate {

    @Id
    @Column(name = "id", updatable = false, nullable = false)
    private String id;

    @Column(name = "tenant_id", nullable = false)
    private String tenantId;

    @Column(name = "finca_id", nullable = false)
    private String fincaId;

    @Column(name = "parcela_id", nullable = false)
    private String parcelaId;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_sensor", nullable = false)
    private TipoSensor tipoSensor;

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

    @Enumerated(EnumType.STRING)
    @Column(name = "sync_estado", nullable = false)
    private SyncEstado syncEstado;

    @PrePersist
    public void prePersist() {
        if (this.id == null) {
            this.id = UlidCreator.getUlid().toString();
        }
        this.syncEstado = SyncEstado.PENDIENTE;
    }
}