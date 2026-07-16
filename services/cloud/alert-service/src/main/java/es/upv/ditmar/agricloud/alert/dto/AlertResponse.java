package es.upv.ditmar.agricloud.alert.dto;

import es.upv.ditmar.agricloud.alert.model.AlertType;
import es.upv.ditmar.agricloud.alert.model.EstadoAlerta;
import es.upv.ditmar.agricloud.alert.model.Severidad;
import es.upv.ditmar.agricloud.alert.model.TipoSensor;
import lombok.Builder;
import lombok.Data;

import java.time.Instant;

@Data
@Builder
public class AlertResponse {
    private String id;
    private String fincaId;
    private String parcelaId;
    private String deviceId;
    private TipoSensor tipoSensor;
    private AlertType tipoAlerta;
    private Severidad severidad;
    private String mensaje;
    private Double valorMedido;
    private String unidad;
    private Double confianza;
    private String accionTomada;
    private Integer duracionMinutos;
    private String decision;
    private EstadoAlerta estado;
    private Instant occurredAt;
    private Instant resolvedAt;
}