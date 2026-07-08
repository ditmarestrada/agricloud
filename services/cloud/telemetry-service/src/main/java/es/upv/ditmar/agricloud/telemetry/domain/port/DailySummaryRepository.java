package es.upv.ditmar.agricloud.telemetry.domain.port;

import es.upv.ditmar.agricloud.telemetry.domain.model.DailySummary;

public interface DailySummaryRepository {
    void save(DailySummary summary);
}