package es.upv.ditmar.agricloud.telemetry.domain.event;

import es.upv.ditmar.agricloud.telemetry.domain.model.LecturaAlert;
import lombok.Value;

import java.time.Instant;

@Value
public class LecturaRecibidaEvent {
    LecturaAlert lectura;
    Instant occurredAt;
}
