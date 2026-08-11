package es.upv.ditmar.agricloud.edge.sync.model;

import com.github.f4b6a3.ulid.UlidCreator;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Entity
@Table(name = "sync_logs")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SyncLog {

    @Id
    @Column(name = "id", updatable = false, nullable = false)
    private String id;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_sync", nullable = false)
    private TipoSync tipoSync;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado", nullable = false)
    private SyncLogEstado estado;

    @Column(name = "registros_enviados")
    private Integer registrosEnviados;

    @Column(name = "error_mensaje", columnDefinition = "TEXT")
    private String errorMensaje;

    @Column(name = "reintentos")
    private Integer reintentos = 0;

    @Column(name = "started_at", nullable = false)
    private Instant startedAt;

    @Column(name = "finished_at")
    private Instant finishedAt;

    @Column(name = "detalle", columnDefinition = "TEXT")
    private String detalle;

    @PrePersist
    public void prePersist() {
        if (this.id == null) {
            this.id = UlidCreator.getUlid().toString();
        }
        this.startedAt = Instant.now();
        this.estado = SyncLogEstado.INICIADO;
    }
}