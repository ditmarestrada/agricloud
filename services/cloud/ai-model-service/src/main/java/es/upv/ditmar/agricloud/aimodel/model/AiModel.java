package es.upv.ditmar.agricloud.aimodel.model;

import com.github.f4b6a3.ulid.UlidCreator;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Entity
@Table(name = "ai_models")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AiModel {

    @Id
    @Column(name = "id", updatable = false, nullable = false)
    private String id; // ULID

    @Column(name = "tenant_id", nullable = false)
    private String tenantId;

    @Column(nullable = false)
    private String version; // e.g. "v1.0.0"

    @Column(nullable = false)
    private String nombre;

    @Column
    private String descripcion;

    @Column(name = "file_path", nullable = false)
    private String filePath; // /app/models/{tenantId}/{version}.tflite

    @Column(name = "file_size")
    private Long fileSize; // bytes

    @Column(name = "checksum", nullable = false)
    private String checksum; // SHA-256

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ModelEstado estado;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "activated_at")
    private Instant activatedAt;

    @PrePersist
    public void prePersist() {
        if (this.id == null) {
            this.id = UlidCreator.getUlid().toString();
        }
        this.createdAt = Instant.now();
        this.estado = ModelEstado.SUBIDO;
    }
}