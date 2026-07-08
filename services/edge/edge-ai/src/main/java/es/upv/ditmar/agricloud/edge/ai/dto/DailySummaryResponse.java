package es.upv.ditmar.agricloud.edge.ai.dto;

import es.upv.ditmar.agricloud.edge.ai.model.SyncEstado;
import lombok.Builder;
import lombok.Data;

import java.time.Instant;

@Data
@Builder
public class DailySummaryResponse {
    private String id;
    private String tenantId;
    private String fincaId;
    private String parcelaId;
    private Instant dayStart;
    private Double humedadMedia;
    private Double temperaturaMedia;
    private Integer lecturasRecibidas;
    private Integer alertasCriticas;
    private Integer riegosNormales;
    private Integer riegosUrgentes;
    private SyncEstado syncEstado;
}