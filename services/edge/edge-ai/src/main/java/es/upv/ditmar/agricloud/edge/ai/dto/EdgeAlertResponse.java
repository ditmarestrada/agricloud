package es.upv.ditmar.agricloud.edge.ai.dto;

import es.upv.ditmar.agricloud.edge.ai.model.AccionTomada;
import es.upv.ditmar.agricloud.edge.ai.model.SyncEstado;
import es.upv.ditmar.agricloud.edge.ai.model.TipoSensor;
import lombok.Builder;
import lombok.Data;

import java.time.Instant;

@Data
@Builder
public class EdgeAlertResponse {
    private String id;
    private String tenantId;
    private String fincaId;
    private String parcelaId;
    private String deviceId;
    private TipoSensor tipoSensor;
    private Double valor;
    private Double confianza;
    private AccionTomada accionTomada;
    private Instant occurredAt;
    private SyncEstado syncEstado;
}