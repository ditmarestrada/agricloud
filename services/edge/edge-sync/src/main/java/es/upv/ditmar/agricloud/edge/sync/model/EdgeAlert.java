package es.upv.ditmar.agricloud.edge.sync.model;

import jakarta.persistence.*;
import lombok.Data;

import java.time.Instant;

@Entity
@Table(name = "edge_alerts")
@Data
public class EdgeAlert {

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

    @Column(name = "tipo_sensor", nullable = false)
    private String tipoSensor;

    @Column(nullable = false)
    private Double valor;

    @Column(nullable = false)
    private String unidad;

    @Column(nullable = false)
    private Double confianza;

    @Column(name = "tipo_alerta", nullable = false)
    private String tipoAlerta;

    @Column(name = "severidad", nullable = false)
    private String severidad;

    @Column(name = "decision")
    private String decision;
    
    @Column(name = "accion_tomada")
    private String accionTomada;

    @Column(name = "duracion_minutos")
    private Integer duracionMinutos;
    
    @Column(name = "occurred_at", nullable = false)
    private Instant occurredAt;

    @Enumerated(EnumType.STRING)
    @Column(name = "sync_estado", nullable = false)
    private SyncEstado syncEstado;
}