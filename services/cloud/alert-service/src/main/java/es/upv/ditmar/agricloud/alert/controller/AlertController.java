package es.upv.ditmar.agricloud.alert.controller;

import es.upv.ditmar.agricloud.alert.dto.AlertResponse;
import es.upv.ditmar.agricloud.alert.model.EstadoAlerta;
import es.upv.ditmar.agricloud.alert.model.Severidad;
import es.upv.ditmar.agricloud.alert.service.AlertService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;

@RestController
@RequestMapping("/api/alerts")
@RequiredArgsConstructor
public class AlertController {

    private final AlertService alertService;

    @GetMapping
    public ResponseEntity<Page<AlertResponse>> getAlerts(
            @RequestHeader("X-Tenant-ID") String tenantId,
            @RequestParam(required = false) String fincaId,
            @RequestParam(required = false) String parcelaId,
            @RequestParam(required = false) String deviceId,
            @RequestParam(required = false) Severidad severidad,
            @RequestParam(required = false) EstadoAlerta estado,
            @RequestParam(required = false) Instant desde,
            @RequestParam(required = false) Instant hasta,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {

        return ResponseEntity.ok(
                alertService.findByFilters(tenantId, fincaId, parcelaId, deviceId, severidad, estado, desde, hasta, page, size));
    }

    @GetMapping("/{id}")
    public ResponseEntity<AlertResponse> getById(
            @RequestHeader("X-Tenant-ID") String tenantId,
            @PathVariable String id) {

        return ResponseEntity.ok(alertService.findById(tenantId, id));
    }

    @PutMapping("/{id}/resolve")
    public ResponseEntity<AlertResponse> resolve(
            @RequestHeader("X-Tenant-ID") String tenantId,
            @PathVariable String id) {

        return ResponseEntity.ok(alertService.resolve(tenantId, id));
    }

    @PutMapping("/{id}/ignore")
    public ResponseEntity<AlertResponse> ignore(
            @RequestHeader("X-Tenant-ID") String tenantId,
            @PathVariable String id) {

        return ResponseEntity.ok(alertService.ignore(tenantId, id));
    }
}