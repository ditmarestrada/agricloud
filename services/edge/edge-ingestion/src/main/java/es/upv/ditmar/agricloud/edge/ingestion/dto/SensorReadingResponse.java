package es.upv.ditmar.agricloud.edge.ingestion.dto;

import es.upv.ditmar.agricloud.edge.ingestion.model.SyncEstado;
import es.upv.ditmar.agricloud.edge.ingestion.model.TipoSensor;
import lombok.Builder;
import lombok.Data;

import java.time.Instant;

@Data
@Builder
public class SensorReadingResponse {
    private String id;
    private String tenantId;
    private String fincaId;
    private String parcelaId;
    private String deviceId;
    private TipoSensor tipoSensor;
    private Double valor;
    private String unidad;
    private Instant occurredAt;
    private Instant createdAt;
    private SyncEstado syncEstado;
}