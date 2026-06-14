package es.upv.ditmar.agricloud.telemetry.infrastructure.persistence;

import es.upv.ditmar.agricloud.telemetry.domain.model.TipoAgregado;
import es.upv.ditmar.agricloud.telemetry.domain.model.TipoLectura;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Entity
@Table(name = "lecturas_sensor")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LecturaEntity {

    @Id
    @Column(name = "id", updatable = false, nullable = false)
    private String id;

    @Column(name = "tenant_id", nullable = false)
    private String tenantId;

    @Column(name = "device_id", nullable = false)
    private String deviceId;

    @Column(name = "parcela_id", nullable = false)
    private String parcelaId;

    @Column(name = "finca_id", nullable = false)
    private String fincaId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TipoLectura tipo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TipoAgregado agregado;

    @Column(nullable = false)
    private Double valor;

    @Column
    private String unidad;

    @Column(nullable = false)
    private Instant timestamp;

    @Column(name = "received_at", nullable = false)
    private Instant receivedAt;
}
