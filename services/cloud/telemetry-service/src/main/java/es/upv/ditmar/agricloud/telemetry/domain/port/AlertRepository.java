package es.upv.ditmar.agricloud.telemetry.domain.port;

import es.upv.ditmar.agricloud.telemetry.domain.model.LecturaAlert;

public interface AlertRepository {
    void save(LecturaAlert alert);
}