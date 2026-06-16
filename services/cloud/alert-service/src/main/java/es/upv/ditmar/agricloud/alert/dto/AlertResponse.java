package es.upv.ditmar.agricloud.alert.dto;

import es.upv.ditmar.agricloud.alert.model.AlertType;
import es.upv.ditmar.agricloud.alert.model.EstadoAlerta;
import es.upv.ditmar.agricloud.alert.model.Severidad;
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
    private AlertType tipo;
    private Severidad severidad;
    private String mensaje;
    private Double valorMedido;
    private Double umbralSuperado;
    private EstadoAlerta estado;
    private Instant createdAt;
    private Instant resolvedAt;
}