package es.upv.ditmar.agricloud.device.model;

import com.github.f4b6a3.ulid.UlidCreator;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.locationtech.jts.geom.Point;

import java.time.Instant;

@Entity
@Table(name = "dispositivos")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Dispositivo {

    @Id
    @Column(name = "id", updatable = false, nullable = false)
    private String id;

    @Column(name = "tenant_id", nullable = false)
    private String tenantId;

    @Column(name = "parcela_id", nullable = false)
    private String parcelaId;

    @Column(name = "finca_id", nullable = false)
    private String fincaId;

    @Column(nullable = false)
    private String nombre;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TipoDispositivo tipo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private SubtipoDispositivo subtipo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private EstadoDispositivo estado = EstadoDispositivo.REGISTRADO;

    @Column(columnDefinition = "geometry(Point, 4326)")
    private Point coordenadas;

    @Column(name = "umbral_minimo")
    private Double umbralMinimo;

    @Column(name = "umbral_maximo")
    private Double umbralMaximo;

    @Column
    private String descripcion;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @PrePersist
    public void prePersist() {
        if (this.id == null) {
            this.id = UlidCreator.getUlid().toString();
        }
        this.createdAt = Instant.now();
        this.updatedAt = Instant.now();
    }

    @PreUpdate
    public void preUpdate() {
        this.updatedAt = Instant.now();
    }
}