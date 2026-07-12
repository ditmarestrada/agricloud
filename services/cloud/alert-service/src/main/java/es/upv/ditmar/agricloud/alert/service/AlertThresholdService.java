package es.upv.ditmar.agricloud.alert.service;

import es.upv.ditmar.agricloud.alert.client.DeviceInfo;
import es.upv.ditmar.agricloud.alert.client.DeviceServiceClient;
import es.upv.ditmar.agricloud.alert.dto.AlertThresholdRequest;
import es.upv.ditmar.agricloud.alert.dto.AlertThresholdResponse;
import es.upv.ditmar.agricloud.alert.model.AlertThreshold;
import es.upv.ditmar.agricloud.alert.repository.AlertThresholdRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class AlertThresholdService {

    private final AlertThresholdRepository thresholdRepository;
    private final DeviceServiceClient deviceServiceClient;

    public List<AlertThresholdResponse> findAllByTenant(String tenantId) {
        return thresholdRepository.findByTenantIdAndActivoTrue(tenantId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public AlertThresholdResponse createOrUpdate(String tenantId, AlertThresholdRequest request) {
        validarDispositivo(tenantId, request);

        if (request.getValorMinimo() != null && request.getValorMaximo() != null
                && request.getValorMinimo() >= request.getValorMaximo()) {
            throw new IllegalArgumentException(
                    "valorMinimo debe ser menor que valorMaximo");
        }

        AlertThreshold threshold = thresholdRepository
                .findByTenantIdAndDeviceIdAndTipoSensor(tenantId, request.getDeviceId(), request.getTipoSensor())
                .orElse(AlertThreshold.builder()
                        .tenantId(tenantId)
                        .deviceId(request.getDeviceId())
                        .tipoSensor(request.getTipoSensor())
                        .build());

        threshold.setValorMinimo(request.getValorMinimo());
        threshold.setValorMaximo(request.getValorMaximo());
        threshold.setActivo(true);

        AlertThreshold saved = thresholdRepository.save(threshold);
        log.info("Umbral guardado id={} device={} tipoSensor={}", saved.getId(), saved.getDeviceId(), saved.getTipoSensor());
        return toResponse(saved);
    }

    private void validarDispositivo(String tenantId, AlertThresholdRequest request) {
        DeviceInfo device = deviceServiceClient.obtenerDispositivo(tenantId, request.getDeviceId());

        if (!"SENSOR".equals(device.getTipo())) {
            throw new IllegalArgumentException(
                    "Los umbrales solo aplican a dispositivos de tipo SENSOR");
        }

        if (!request.getTipoSensor().name().equals(device.getSubtipo())) {
            throw new IllegalArgumentException(
                    "El tipoSensor " + request.getTipoSensor()
                            + " no coincide con el subtipo real del dispositivo (" + device.getSubtipo() + ")");
        }
    }

    @Transactional
    public void delete(String tenantId, String id) {
        AlertThreshold threshold = thresholdRepository.findByIdAndTenantId(id, tenantId)
                .orElseThrow(() -> new EntityNotFoundException("Umbral no encontrado: " + id));
        thresholdRepository.delete(threshold);
        log.info("Umbral eliminado id={}", id);
    }

    private AlertThresholdResponse toResponse(AlertThreshold t) {
        return AlertThresholdResponse.builder()
                .id(t.getId())
                .deviceId(t.getDeviceId())
                .tipoSensor(t.getTipoSensor())
                .valorMinimo(t.getValorMinimo())
                .valorMaximo(t.getValorMaximo())
                .activo(t.getActivo())
                .build();
    }

    public AlertThresholdResponse findByDevice(String tenantId, String deviceId) {
        return thresholdRepository.findByTenantIdAndDeviceIdAndActivoTrue(tenantId, deviceId)
                .stream()
                .findFirst()
                .map(this::toResponse)
                .orElseThrow(() -> new EntityNotFoundException(
                        "No hay umbral configurado para el dispositivo: " + deviceId));
    }
}