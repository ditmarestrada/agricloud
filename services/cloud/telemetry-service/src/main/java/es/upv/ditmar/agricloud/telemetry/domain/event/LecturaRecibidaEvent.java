package es.upv.ditmar.agricloud.telemetry.domain.event;

import es.upv.ditmar.agricloud.telemetry.domain.model.LecturaEdgeAlert;
import lombok.Value;

import java.time.Instant;

@Value
public class LecturaRecibidaEvent {
    LecturaEdgeAlert lectura;
    Instant occurredAt;
}
