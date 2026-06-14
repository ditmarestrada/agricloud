package es.upv.ditmar.agricloud.telemetry.adapter.api.dto.request;

import es.upv.ditmar.agricloud.telemetry.domain.model.TipoLectura;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.Instant;

@Data
public class HistoricoRequest {

    @NotNull(message = "El tipo de lectura es requerido")
    private TipoLectura tipo;

    @NotNull(message = "La fecha desde es requerida")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
    private Instant desde;

    @NotNull(message = "La fecha hasta es requerida")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
    private Instant hasta;

    private int limite = 500;
}
