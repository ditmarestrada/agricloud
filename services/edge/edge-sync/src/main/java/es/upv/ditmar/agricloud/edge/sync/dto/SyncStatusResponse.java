package es.upv.ditmar.agricloud.edge.sync.dto;

import lombok.Builder;
import lombok.Data;

import java.time.Instant;

@Data
@Builder
public class SyncStatusResponse {
    private Boolean cloudConectado;
    private Instant ultimaSyncAlert;
    private Instant ultimaSyncHourly;
    private Instant ultimaSyncDaily;
    private Long pendientesAlert;
    private Long pendientesHourly;
    private Long pendientesDaily;
    private String modeloActivo;
}