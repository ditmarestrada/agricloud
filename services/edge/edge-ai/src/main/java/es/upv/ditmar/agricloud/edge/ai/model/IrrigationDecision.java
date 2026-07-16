package es.upv.ditmar.agricloud.edge.ai.model;

import com.github.f4b6a3.ulid.UlidCreator;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Entity
@Table(name = "irrigation_decisions")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class IrrigationDecision {

    @Id
    @Column(name = "id", updatable = false, nullable = false)
    private String id;

    @Column(name = "tenant_id", nullable = false)
    private String tenantId;

    @Column(name = "finca_id", nullable = false)
    private String fincaId;

    @Column(name = "parcela_id", nullable = false)
    private String parcelaId;

    @Column(name = "device_id", nullable = false)
    private String deviceId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private DecisionRiego decision;

    @Enumerated(EnumType.STRING)
    @Column(name = "accion_tomada",nullable = false)
    private AccionTomada accionTomada;

    @Column(name = "duracion_minutos", nullable = false)
    private Integer duracionMinutos;

    @Column(nullable = false)
    private Double confianza;

    @Column(name = "occurred_at", nullable = false)
    private Instant occurredAt;

    @PrePersist
    public void prePersist() {
        if (this.id == null) {
            this.id = UlidCreator.getUlid().toString();
        }
    }
}