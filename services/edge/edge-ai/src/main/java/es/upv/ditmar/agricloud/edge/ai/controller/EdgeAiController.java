package es.upv.ditmar.agricloud.edge.ai.controller;

import es.upv.ditmar.agricloud.edge.ai.dto.DailySummaryResponse;
import es.upv.ditmar.agricloud.edge.ai.dto.EdgeAlertResponse;
import es.upv.ditmar.agricloud.edge.ai.dto.HourlyAggregateResponse;
import es.upv.ditmar.agricloud.edge.ai.dto.ModelStatusResponse;
import es.upv.ditmar.agricloud.edge.ai.model.SyncEstado;
import es.upv.ditmar.agricloud.edge.ai.repository.DailySummaryRepository;
import es.upv.ditmar.agricloud.edge.ai.repository.EdgeAlertRepository;
import es.upv.ditmar.agricloud.edge.ai.repository.HourlyAggregateRepository;
import es.upv.ditmar.agricloud.edge.ai.scheduler.DailySummaryScheduler;
import es.upv.ditmar.agricloud.edge.ai.tflite.ModelManagementService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;

@RestController
@RequestMapping("/api/edge/ai")
@RequiredArgsConstructor
public class EdgeAiController {

    private final EdgeAlertRepository edgeAlertRepository;
    private final HourlyAggregateRepository hourlyAggregateRepository;
    private final DailySummaryRepository dailySummaryRepository;
    private final ModelManagementService modelManagementService;

    private final DailySummaryScheduler dailySummaryScheduler;

    @GetMapping("/alerts")
    public ResponseEntity<Page<EdgeAlertResponse>> getAlerts(
            @RequestParam(required = false) String parcelaId,
            @RequestParam(required = false) SyncEstado syncEstado,
            @RequestParam(required = false) Instant desde,
            @RequestParam(required = false) Instant hasta,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size) {

        return ResponseEntity.ok(
                edgeAlertRepository.findByFilters(parcelaId, syncEstado, desde, hasta,
                                PageRequest.of(page, size))
                        .map(a -> EdgeAlertResponse.builder()
                                .id(a.getId())
                                .tenantId(a.getTenantId())
                                .fincaId(a.getFincaId())
                                .parcelaId(a.getParcelaId())
                                .deviceId(a.getDeviceId())
                                .tipoSensor(a.getTipoSensor())
                                .valor(a.getValor())
                                .confianza(a.getConfianza())
                                .accionTomada(a.getAccionTomada())
                                .occurredAt(a.getOccurredAt())
                                .syncEstado(a.getSyncEstado())
                                .build()));
    }

    @GetMapping("/aggregates/hourly")
    public ResponseEntity<List<HourlyAggregateResponse>> getHourlyAggregates(
            @RequestParam(required = false) String parcelaId,
            @RequestParam(required = false) SyncEstado syncEstado) {

        List<HourlyAggregateResponse> result = hourlyAggregateRepository
                .findBySyncEstadoOrderByPeriodStartAsc(
                        syncEstado != null ? syncEstado : SyncEstado.PENDIENTE)
                .stream()
                .filter(h -> parcelaId == null || h.getParcelaId().equals(parcelaId))
                .map(h -> HourlyAggregateResponse.builder()
                        .id(h.getId())
                        .tenantId(h.getTenantId())
                        .fincaId(h.getFincaId())
                        .parcelaId(h.getParcelaId())
                        .tipoSensor(h.getTipoSensor())
                        .periodStart(h.getPeriodStart())
                        .valorMedio(h.getValorMedio())
                        .valorMinimo(h.getValorMinimo())
                        .valorMaximo(h.getValorMaximo())
                        .numLecturas(h.getNumLecturas())
                        .syncEstado(h.getSyncEstado())
                        .build())
                .toList();

        return ResponseEntity.ok(result);
    }

    @GetMapping("/summaries/daily")
    public ResponseEntity<List<DailySummaryResponse>> getDailySummaries(
            @RequestParam(required = false) String parcelaId,
            @RequestParam(required = false) SyncEstado syncEstado) {

        List<DailySummaryResponse> result = dailySummaryRepository
                .findBySyncEstadoOrderByDayStartAsc(
                        syncEstado != null ? syncEstado : SyncEstado.PENDIENTE)
                .stream()
                .filter(d -> parcelaId == null || d.getParcelaId().equals(parcelaId))
                .map(d -> DailySummaryResponse.builder()
                        .id(d.getId())
                        .tenantId(d.getTenantId())
                        .fincaId(d.getFincaId())
                        .parcelaId(d.getParcelaId())
                        .dayStart(d.getDayStart())
                        .humedadMedia(d.getHumedadMedia())
                        .temperaturaMedia(d.getTemperaturaMedia())
                        .lecturasRecibidas(d.getLecturasRecibidas())
                        .alertasCriticas(d.getAlertasCriticas())
                        .riegosNormales(d.getRiegosNormales())
                        .riegosUrgentes(d.getRiegosUrgentes())
                        .syncEstado(d.getSyncEstado())
                        .build())
                .toList();

        return ResponseEntity.ok(result);
    }

    @GetMapping("/model/status")
    public ResponseEntity<ModelStatusResponse> getModelStatus() {
        return ResponseEntity.ok(ModelStatusResponse.builder()
                .version(modelManagementService.getVersion())
                .filePath(modelManagementService.getModelPath())
                .loadedAt(modelManagementService.getLoadedAt())
                .inferenceCount(modelManagementService.getInferenceCount())
                .fallbackActivo(modelManagementService.isFallbackActivo())
                .build());
    }

    @PostMapping("/model/reload")
    public ResponseEntity<ModelStatusResponse> reloadModel(
            @RequestParam String modelPath,
            @RequestParam String version) {
        modelManagementService.reload(modelPath, version);
        return ResponseEntity.ok(ModelStatusResponse.builder()
                .version(modelManagementService.getVersion())
                .filePath(modelManagementService.getModelPath())
                .loadedAt(modelManagementService.getLoadedAt())
                .inferenceCount(modelManagementService.getInferenceCount())
                .fallbackActivo(modelManagementService.isFallbackActivo())
                .build());
    }

    @PostMapping("/trigger-daily-summary")
    public ResponseEntity<Void> forzarDailySummary() {
        dailySummaryScheduler.calcularResumenDiario(); // o como se llame el método real con @Scheduled
        return ResponseEntity.ok().build();
    }
}