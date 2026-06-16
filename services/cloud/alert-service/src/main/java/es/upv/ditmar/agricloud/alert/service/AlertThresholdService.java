package es.upv.ditmar.agricloud.alert.service;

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

    public List<AlertThresholdResponse> findAllByTenant(String tenantId) {
        return thresholdRepository.findByTenantIdAndActivoTrue(tenantId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public AlertThresholdResponse createOrUpdate(String tenantId, AlertThresholdRequest request) {
        // Si ya existe un umbral para ese device + tipoSensor, lo actualiza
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
}