package es.upv.ditmar.agricloud.telemetry.adapter.api.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.Instant;

@Data
public class HourlyAggregateRequest {

    @NotBlank(message = "El tipo de sensor es requerido")
    private String tipoSensor;

    @NotNull(message = "La fecha desde es requerida")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
    private Instant desde;

    @NotNull(message = "La fecha hasta es requerida")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
    private Instant hasta;
}