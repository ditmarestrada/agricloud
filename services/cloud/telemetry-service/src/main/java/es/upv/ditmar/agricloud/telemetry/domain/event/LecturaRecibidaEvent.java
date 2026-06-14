package es.upv.ditmar.agricloud.telemetry.domain.event;

import es.upv.ditmar.agricloud.telemetry.domain.model.LecturaSensor;
import lombok.Value;

import java.time.Instant;

@Value
public class LecturaRecibidaEvent {
    LecturaSensor lectura;
    Instant occurredAt;
}
