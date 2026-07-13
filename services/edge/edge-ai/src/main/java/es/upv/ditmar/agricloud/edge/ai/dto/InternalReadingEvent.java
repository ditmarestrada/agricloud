package es.upv.ditmar.agricloud.edge.ai.dto;

import es.upv.ditmar.agricloud.edge.ai.model.TipoSensor;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class InternalReadingEvent {
    private String tenantId;
    private String fincaId;
    private String parcelaId;
    private String deviceId;
    private TipoSensor tipoSensor;
    private Double valor;
    private String unidad;
    private Instant occurredAt;
    private String accionTomada;
}