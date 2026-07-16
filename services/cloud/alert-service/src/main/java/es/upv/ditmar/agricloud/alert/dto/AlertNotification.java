package es.upv.ditmar.agricloud.alert.dto;

import es.upv.ditmar.agricloud.alert.model.AlertType;
import es.upv.ditmar.agricloud.alert.model.Severidad;
import es.upv.ditmar.agricloud.alert.model.TipoSensor;
import lombok.Builder;
import lombok.Data;

import java.time.Instant;

@Data
@Builder
public class AlertNotification {
    private String id;
    private String fincaId;
    private String parcelaId;
    private String deviceId;
    private TipoSensor tipoSensor;
    private AlertType tipoAlerta;
    private Severidad severidad;
    private String mensaje;
    private Instant occurredAt;
}