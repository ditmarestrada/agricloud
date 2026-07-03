package es.upv.ditmar.agricloud.edge.ingestion.controller;

import es.upv.ditmar.agricloud.edge.ingestion.dto.EdgeStatsResponse;
import es.upv.ditmar.agricloud.edge.ingestion.dto.SensorReadingResponse;
import es.upv.ditmar.agricloud.edge.ingestion.model.SyncEstado;
import es.upv.ditmar.agricloud.edge.ingestion.model.TipoSensor;
import es.upv.ditmar.agricloud.edge.ingestion.service.IngestionService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/edge/readings")
@RequiredArgsConstructor
public class EdgeReadingController {

    private final IngestionService ingestionService;

    @GetMapping
    public ResponseEntity<Page<SensorReadingResponse>> getReadings(
            @RequestParam(required = false) String parcelaId,
            @RequestParam(required = false) String deviceId,
            @RequestParam(required = false) TipoSensor tipoSensor,
            @RequestParam(required = false) SyncEstado syncEstado,
            @RequestParam(required = false) Instant desde,
            @RequestParam(required = false) Instant hasta,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size) {

        return ResponseEntity.ok(
                ingestionService.findByFilters(parcelaId, deviceId, tipoSensor,
                        syncEstado, desde, hasta, page, size));
    }

    @GetMapping("/pending")
    public ResponseEntity<List<SensorReadingResponse>> getPending() {
        return ResponseEntity.ok(ingestionService.findPending());
    }

    @Transactional
    @PutMapping("/sync-batch")
    public ResponseEntity<Map<String, Integer>> markAsSynced(
            @RequestBody List<String> ids) {
        int marcadas = ingestionService.markAsSynced(ids);
        return ResponseEntity.ok(Map.of("marcadas", marcadas));
    }

    @GetMapping("/stats")
    public ResponseEntity<EdgeStatsResponse> getStats() {
        return ResponseEntity.ok(ingestionService.getStats());
    }
}