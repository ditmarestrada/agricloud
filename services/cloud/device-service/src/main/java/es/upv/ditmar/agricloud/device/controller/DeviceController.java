package es.upv.ditmar.agricloud.device.controller;

import es.upv.ditmar.agricloud.device.dto.*;
import es.upv.ditmar.agricloud.device.service.DeviceService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/devices")
@RequiredArgsConstructor
public class DeviceController {

    private final DeviceService deviceService;

    @PostMapping
    public ResponseEntity<DispositivoResponse> create(
            @Valid @RequestBody DispositivoRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(deviceService.create(request));
    }

    @GetMapping
    public ResponseEntity<List<DispositivoResponse>> findAll(
            @RequestParam(required = false) String parcelaId,
            @RequestParam(required = false) String fincaId,
            @RequestParam(required = false) String tipo,
            @RequestParam(required = false) String estado) {
        return ResponseEntity.ok(deviceService.findAll(parcelaId, fincaId, tipo, estado));
    }

    @GetMapping("/{deviceId}")
    public ResponseEntity<DispositivoResponse> findById(@PathVariable String deviceId) {
        return ResponseEntity.ok(deviceService.findById(deviceId));
    }

    @PutMapping("/{deviceId}")
    public ResponseEntity<DispositivoResponse> update(
            @PathVariable String deviceId,
            @Valid @RequestBody DispositivoUpdateRequest request) {
        return ResponseEntity.ok(deviceService.update(deviceId, request));
    }

    @PatchMapping("/{deviceId}/estado")
    public ResponseEntity<DispositivoResponse> cambiarEstado(
            @PathVariable String deviceId,
            @Valid @RequestBody EstadoRequest request) {
        return ResponseEntity.ok(deviceService.cambiarEstado(deviceId, request));
    }

    @PatchMapping("/{deviceId}/umbrales")
    public ResponseEntity<DispositivoResponse> configurarUmbrales(
            @PathVariable String deviceId,
            @RequestBody UmbralRequest request) {
        return ResponseEntity.ok(deviceService.configurarUmbrales(deviceId, request));
    }

    @DeleteMapping("/{deviceId}")
    public ResponseEntity<Void> delete(@PathVariable String deviceId) {
        deviceService.delete(deviceId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/parcela/{parcelaId}")
    public ResponseEntity<List<DispositivoResponse>> findByParcela(
            @PathVariable String parcelaId) {
        return ResponseEntity.ok(deviceService.findByParcela(parcelaId));
    }

    /**
     * Endpoint interno — usado por Alert Service para consultar umbrales.
     * No requiere X-Tenant-ID en header porque el tenantId viene en la URL
     * para comunicación interna entre microservicios.
     */
    @GetMapping("/{deviceId}/thresholds")
    public ResponseEntity<DeviceThresholdResponse> getUmbrales(
            @PathVariable String deviceId,
            @RequestParam String tenantId) {

        return ResponseEntity.ok(deviceService.getUmbrales(deviceId, tenantId));
    }
}