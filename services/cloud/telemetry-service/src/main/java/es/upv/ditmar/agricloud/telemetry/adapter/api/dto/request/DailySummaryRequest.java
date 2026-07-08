package es.upv.ditmar.agricloud.telemetry.adapter.api.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.Instant;

@Data
public class DailySummaryRequest {

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
    private Instant desde;    // opcional — sin filtro devuelve todos

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
    private Instant hasta;    // opcional

    @Min(0)
    private int page = 0;

    @Min(1)
    @Max(100)
    private int size = 20;
}