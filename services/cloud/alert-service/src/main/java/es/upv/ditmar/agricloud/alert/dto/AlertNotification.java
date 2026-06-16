package es.upv.ditmar.agricloud.alert.dto;

import es.upv.ditmar.agricloud.alert.model.AlertType;
import es.upv.ditmar.agricloud.alert.model.Severidad;
import lombok.Builder;
import lombok.Data;

import java.time.Instant;

@Data
@Builder
public class AlertNotification {
    private String id;
    private String parcelaId;
    private AlertType tipo;
    private Severidad severidad;
    private String mensaje;
    private Instant createdAt;
}