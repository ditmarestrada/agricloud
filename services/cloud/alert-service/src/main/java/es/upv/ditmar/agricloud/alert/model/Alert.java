package es.upv.ditmar.agricloud.alert.model;

import com.github.f4b6a3.ulid.UlidCreator;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Entity
@Table(name = "alerts")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Alert {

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

    @Column(name = "valor_medido", nullable = false)
    private Double valorMedido;

    @Column(name = "unidad", nullable = false)
    private String unidad;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_alerta", nullable = false)
    private AlertType tipoAlerta;

    @Enumerated(EnumType.STRING)
    @Column(name = "severidad", nullable = false)
    private Severidad severidad;

    @Column(name = "confianza", nullable = false)
    private Double confianza;

    @Column(name = "accion_tomada")
    private String accionTomada;

    @Column(name = "duracion_minutos")
    private Integer duracionMinutos;

    @Column(name = "decision")
    private String decision;

    @Column(name = "mensaje")
    private String mensaje;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado", nullable = false)
    private EstadoAlerta estado;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "occurred_at")
    private Instant occurredAt;

    @Column(name = "resolved_at")
    private Instant resolvedAt;

    @PrePersist
    public void prePersist() {
        this.createdAt = Instant.now();
        this.estado = EstadoAlerta.ACTIVA;
    }
}