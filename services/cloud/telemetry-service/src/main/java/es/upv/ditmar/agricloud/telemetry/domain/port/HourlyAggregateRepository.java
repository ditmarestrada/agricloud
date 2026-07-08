package es.upv.ditmar.agricloud.telemetry.domain.port;

import es.upv.ditmar.agricloud.telemetry.domain.model.HourlyAggregate;

public interface HourlyAggregateRepository {
    void save(HourlyAggregate aggregate);
}