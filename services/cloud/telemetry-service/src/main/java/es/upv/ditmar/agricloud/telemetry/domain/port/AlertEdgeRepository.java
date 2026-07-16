package es.upv.ditmar.agricloud.telemetry.domain.port;

import es.upv.ditmar.agricloud.telemetry.domain.model.LecturaEdgeAlert;

public interface AlertEdgeRepository {
    void save(LecturaEdgeAlert alert);
}