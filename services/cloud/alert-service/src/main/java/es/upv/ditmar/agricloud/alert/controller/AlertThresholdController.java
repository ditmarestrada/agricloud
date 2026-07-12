package es.upv.ditmar.agricloud.alert.controller;

import es.upv.ditmar.agricloud.alert.dto.AlertThresholdRequest;
import es.upv.ditmar.agricloud.alert.dto.AlertThresholdResponse;
import es.upv.ditmar.agricloud.alert.service.AlertThresholdService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/alerts/thresholds")
@RequiredArgsConstructor
public class AlertThresholdController {

    private final AlertThresholdService alertThresholdService;

    @GetMapping
    public ResponseEntity<List<AlertThresholdResponse>> getThresholds(
            @RequestHeader("X-Tenant-ID") String tenantId) {

        return ResponseEntity.ok(alertThresholdService.findAllByTenant(tenantId));
    }

    @GetMapping("/device/{deviceId}")
    public ResponseEntity<AlertThresholdResponse> getByDevice(
            @RequestHeader("X-Tenant-ID") String tenantId,
            @PathVariable String deviceId) {
        return ResponseEntity.ok(alertThresholdService.findByDevice(tenantId, deviceId));
    }

    @PostMapping
    public ResponseEntity<AlertThresholdResponse> createOrUpdate(
            @RequestHeader("X-Tenant-ID") String tenantId,
            @Valid @RequestBody AlertThresholdRequest request) {

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(alertThresholdService.createOrUpdate(tenantId, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(
            @RequestHeader("X-Tenant-ID") String tenantId,
            @PathVariable String id) {

        alertThresholdService.delete(tenantId, id);
        return ResponseEntity.noContent().build();
    }
}
