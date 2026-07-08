package es.upv.ditmar.agricloud.edge.ai.model;

import com.github.f4b6a3.ulid.UlidCreator;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Entity
@Table(name = "daily_summaries")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DailySummary {

    @Id
    @Column(name = "id", updatable = false, nullable = false)
    private String id;

    @Column(name = "tenant_id", nullable = false)
    private String tenantId;

    @Column(name = "finca_id", nullable = false)
    private String fincaId;

    @Column(name = "parcela_id", nullable = false)
    private String parcelaId;

    @Column(name = "day_start", nullable = false)
    private Instant dayStart;

    @Column(name = "humedad_media")
    private Double humedadMedia;

    @Column(name = "temperatura_media")
    private Double temperaturaMedia;

    @Column(name = "lecturas_recibidas")
    private Integer lecturasRecibidas;

    @Column(name = "alertas_criticas")
    private Integer alertasCriticas;

    @Column(name = "riegos_normales")
    private Integer riegosNormales;

    @Column(name = "riegos_urgentes")
    private Integer riegosUrgentes;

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