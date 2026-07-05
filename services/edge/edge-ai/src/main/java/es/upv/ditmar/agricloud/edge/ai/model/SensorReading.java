package es.upv.ditmar.agricloud.edge.ai.model;

import jakarta.persistence.*;
import lombok.Data;

import java.time.Instant;

@Entity
@Table(name = "sensor_readings")
@Data
public class SensorReading {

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

    @Column(nullable = false)
    private Double valor;

    @Column(nullable = false)
    private String unidad;

    @Column(name = "occurred_at", nullable = false)
    private Instant occurredAt;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "agregado", nullable = false)
    private Boolean agregado = false;

    @Enumerated(EnumType.STRING)
    @Column(name = "sync_estado", nullable = false)
    private SyncEstado syncEstado;
}