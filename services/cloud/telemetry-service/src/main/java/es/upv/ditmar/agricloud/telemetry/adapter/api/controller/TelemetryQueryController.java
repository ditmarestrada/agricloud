package es.upv.ditmar.agricloud.telemetry.adapter.api.controller;

import es.upv.ditmar.agricloud.telemetry.adapter.api.config.TenantContext;
import es.upv.ditmar.agricloud.telemetry.adapter.api.dto.request.AlertHistoryRequest;
import es.upv.ditmar.agricloud.telemetry.adapter.api.dto.request.DailySummaryRequest;
import es.upv.ditmar.agricloud.telemetry.adapter.api.dto.request.HourlyAggregateRequest;
import es.upv.ditmar.agricloud.telemetry.application.dto.AlertEdgeDto;
import es.upv.ditmar.agricloud.telemetry.application.dto.DailySummaryDto;
import es.upv.ditmar.agricloud.telemetry.application.dto.HourlyAggregateHistoryDto;
import es.upv.ditmar.agricloud.telemetry.application.dto.ParcelaSummaryDto;
import es.upv.ditmar.agricloud.telemetry.application.query.QueryBus;
import es.upv.ditmar.agricloud.telemetry.application.query.alert.GetEdgeAlertHistoryQuery;
import es.upv.ditmar.agricloud.telemetry.application.query.alert.GetLatestAlertByDeviceQuery;
import es.upv.ditmar.agricloud.telemetry.application.query.daily.GetDailySummaryQuery;
import es.upv.ditmar.agricloud.telemetry.application.query.daily.GetLatestDailySummaryQuery;
import es.upv.ditmar.agricloud.telemetry.application.query.hourly.GetHourlyAggregatesQuery;
import es.upv.ditmar.agricloud.telemetry.application.query.hourly.GetLatestHourlyByParcelaQuery;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Optional;

@RestController
@RequestMapping("/api/telemetry")
@RequiredArgsConstructor
public class TelemetryQueryController {

    private final QueryBus queryBus;

    // ---------------------------------------------------------------
    // EDGE ALERTS
    // ---------------------------------------------------------------

    @GetMapping("/edge-alerts")
    public ResponseEntity<Page<AlertEdgeDto>> getAlertHistory(
            @Valid AlertHistoryRequest request) {

        String tenantId = TenantContext.getTenantId();
        Page<AlertEdgeDto> result = queryBus.dispatch(new GetEdgeAlertHistoryQuery(
                tenantId,
                request.getParcelaId(),
                request.getDeviceId(),
                request.getTipoSensor(),
                request.getDesde(),
                request.getHasta(),
                request.getPage(),
                request.getSize()
        ));
        return ResponseEntity.ok(result);
    }

    @GetMapping("/edge-alerts/device/{deviceId}/latest")
    public ResponseEntity<AlertEdgeDto> getLatestAlertByDevice(
            @PathVariable String deviceId) {

        String tenantId = TenantContext.getTenantId();
        Optional<AlertEdgeDto> result = queryBus.dispatch(
                new GetLatestAlertByDeviceQuery(tenantId, deviceId));

        return result
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    // ---------------------------------------------------------------
    // AGREGADOS HORARIOS
    // ---------------------------------------------------------------

    @GetMapping("/parcela/{parcelaId}/hourly")
    public ResponseEntity<HourlyAggregateHistoryDto> getHourlyAggregates(
            @PathVariable String parcelaId,
            @Valid HourlyAggregateRequest request) {

        String tenantId = TenantContext.getTenantId();
        HourlyAggregateHistoryDto result = queryBus.dispatch(new GetHourlyAggregatesQuery(
                tenantId,
                parcelaId,
                request.getTipoSensor(),
                request.getDesde(),
                request.getHasta()
        ));
        return ResponseEntity.ok(result);
    }

    @GetMapping("/parcela/{parcelaId}/summary")
    public ResponseEntity<ParcelaSummaryDto> getParcelaSummary(
            @PathVariable String parcelaId) {

        String tenantId = TenantContext.getTenantId();
        ParcelaSummaryDto result = queryBus.dispatch(
                new GetLatestHourlyByParcelaQuery(tenantId, parcelaId));

        return ResponseEntity.ok(result);
    }

    // ---------------------------------------------------------------
    // RESÚMENES DIARIOS
    // ---------------------------------------------------------------

    @GetMapping("/parcela/{parcelaId}/daily")
    public ResponseEntity<Page<DailySummaryDto>> getDailySummary(
            @PathVariable String parcelaId,
            @Valid DailySummaryRequest request) {

        String tenantId = TenantContext.getTenantId();
        Page<DailySummaryDto> result = queryBus.dispatch(new GetDailySummaryQuery(
                tenantId,
                parcelaId,
                request.getDesde(),
                request.getHasta(),
                request.getPage(),
                request.getSize()
        ));
        return ResponseEntity.ok(result);
    }

    @GetMapping("/parcela/{parcelaId}/daily/latest")
    public ResponseEntity<DailySummaryDto> getLatestDailySummary(
            @PathVariable String parcelaId) {

        String tenantId = TenantContext.getTenantId();
        Optional<DailySummaryDto> result = queryBus.dispatch(
                new GetLatestDailySummaryQuery(tenantId, parcelaId));

        return result
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }
}
