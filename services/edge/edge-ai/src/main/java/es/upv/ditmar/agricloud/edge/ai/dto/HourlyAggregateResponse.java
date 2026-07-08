package es.upv.ditmar.agricloud.edge.ai.dto;

import es.upv.ditmar.agricloud.edge.ai.model.SyncEstado;
import es.upv.ditmar.agricloud.edge.ai.model.TipoSensor;
import lombok.Builder;
import lombok.Data;

import java.time.Instant;

@Data
@Builder
public class HourlyAggregateResponse {
    private String id;
    private String tenantId;
    private String fincaId;
    private String parcelaId;
    private TipoSensor tipoSensor;
    private Instant periodStart;
    private Double valorMedio;
    private Double valorMinimo;
    private Double valorMaximo;
    private Integer numLecturas;
    private SyncEstado syncEstado;
}