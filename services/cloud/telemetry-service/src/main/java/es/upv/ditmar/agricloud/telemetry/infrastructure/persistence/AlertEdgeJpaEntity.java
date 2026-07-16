package es.upv.ditmar.agricloud.telemetry.infrastructure.persistence;

import es.upv.ditmar.agricloud.telemetry.domain.model.TipoSensor;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Entity
@Table(name = "lecturas_edge_alert")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AlertEdgeJpaEntity {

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
    @Column(name = "tipo_sensor", nullable = false)
    private TipoSensor tipoSensor;

    @Column(name = "valor", nullable = false)
    private Double valor;

    @Column(name = "unidad", nullable = false)
    private String unidad;

    @Column(name = "tipo_alerta", nullable = false)
    private String tipoAlerta;

    @Column(name = "severidad", nullable = false)
    private String severidad;

    @Column(name = "confianza", nullable = false)
    private Double confianza;

    @Column(name = "accion_tomada")
    private String accionTomada;

    @Column(name = "duracion_minutos")
    private Integer duracionMinutos;

    @Column(name = "decision")
    private String decision;

    @Column(name = "occurred_at", nullable = false)
    private Instant occurredAt;

    @Column(name = "received_at", nullable = false)
    private Instant receivedAt;
}