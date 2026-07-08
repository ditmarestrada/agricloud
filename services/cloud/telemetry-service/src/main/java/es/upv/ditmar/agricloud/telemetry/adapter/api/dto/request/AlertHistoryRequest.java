package es.upv.ditmar.agricloud.telemetry.adapter.api.dto.request;

import es.upv.ditmar.agricloud.telemetry.domain.model.TipoSensor;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.Instant;

@Data
public class AlertHistoryRequest {

    private String parcelaId;       // opcional — filtra por parcela
    private String deviceId;        // opcional — filtra por dispositivo
    private TipoSensor tipoSensor;  // opcional — filtra por tipo de sensor

    @NotNull(message = "La fecha desde es requerida")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
    private Instant desde;

    @NotNull(message = "La fecha hasta es requerida")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
    private Instant hasta;

    @Min(0)
    private int page = 0;

    @Min(1)
    @Max(100)
    private int size = 20;
}
