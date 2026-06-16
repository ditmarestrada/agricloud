package es.upv.ditmar.agricloud.alert.service;

import es.upv.ditmar.agricloud.alert.dto.AlertNotification;
import es.upv.ditmar.agricloud.alert.dto.AlertPageResponse;
import es.upv.ditmar.agricloud.alert.dto.AlertResponse;
import es.upv.ditmar.agricloud.alert.model.*;
import es.upv.ditmar.agricloud.alert.repository.AlertRepository;
import es.upv.ditmar.agricloud.alert.websocket.AlertWebSocketPublisher;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Slf4j
@Service
@RequiredArgsConstructor
public class AlertService {

    private final AlertRepository alertRepository;
    private final AlertWebSocketPublisher webSocketPublisher;

    @Transactional
    public void createIfNotDuplicate(String tenantId, String fincaId, String parcelaId,
                                     String deviceId, ThresholdEvaluator.EvaluationResult result,
                                     Double valorMedido) {

        // Regla: no duplicar alertas ACTIVAS del mismo tipo para el mismo device
        boolean yaExiste = alertRepository.existsByDeviceIdAndTipoAndEstadoAndTenantId(
                deviceId, result.tipo(), EstadoAlerta.ACTIVA, tenantId);

        if (yaExiste) {
            log.debug("Alerta duplicada ignorada device={} tipo={}", deviceId, result.tipo());
            return;
        }

        Alert alert = Alert.builder()
                .tenantId(tenantId)
                .fincaId(fincaId)
                .parcelaId(parcelaId)
                .deviceId(deviceId)
                .tipo(result.tipo())
                .severidad(result.severidad())
                .mensaje(result.mensaje())
                .valorMedido(valorMedido)
                .umbralSuperado(result.umbralSuperado())
                .build();

        Alert saved = alertRepository.save(alert);
        log.info("Alerta creada id={} tipo={} severidad={}", saved.getId(), saved.getTipo(), saved.getSeveridad());

        webSocketPublisher.publish(tenantId, AlertNotification.builder()
                .id(saved.getId())
                .parcelaId(saved.getParcelaId())
                .tipo(saved.getTipo())
                .severidad(saved.getSeveridad())
                .mensaje(saved.getMensaje())
                .createdAt(saved.getCreatedAt())
                .build());
    }

    public AlertPageResponse findByFilters(String tenantId, String parcelaId,
                                           Severidad severidad, EstadoAlerta estado,
                                           Instant desde, Instant hasta,
                                           int page, int size) {

        Page<Alert> result = alertRepository.findByFilters(
                tenantId, parcelaId, severidad, estado, desde, hasta,
                PageRequest.of(page, size));

        return AlertPageResponse.builder()
                .content(result.getContent().stream().map(this::toResponse).toList())
                .totalElements(result.getTotalElements())
                .totalPages(result.getTotalPages())
                .page(result.getNumber())
                .size(result.getSize())
                .build();
    }

    public AlertResponse findById(String tenantId, String id) {
        Alert alert = alertRepository.findByIdAndTenantId(id, tenantId)
                .orElseThrow(() -> new EntityNotFoundException("Alerta no encontrada: " + id));
        return toResponse(alert);
    }

    @Transactional
    public AlertResponse resolve(String tenantId, String id) {
        Alert alert = alertRepository.findByIdAndTenantId(id, tenantId)
                .orElseThrow(() -> new EntityNotFoundException("Alerta no encontrada: " + id));
        alert.setEstado(EstadoAlerta.RESUELTA);
        alert.setResolvedAt(Instant.now());
        return toResponse(alertRepository.save(alert));
    }

    @Transactional
    public AlertResponse ignore(String tenantId, String id) {
        Alert alert = alertRepository.findByIdAndTenantId(id, tenantId)
                .orElseThrow(() -> new EntityNotFoundException("Alerta no encontrada: " + id));
        alert.setEstado(EstadoAlerta.IGNORADA);
        alert.setResolvedAt(Instant.now());
        return toResponse(alertRepository.save(alert));
    }

    private AlertResponse toResponse(Alert a) {
        return AlertResponse.builder()
                .id(a.getId())
                .fincaId(a.getFincaId())
                .parcelaId(a.getParcelaId())
                .deviceId(a.getDeviceId())
                .tipo(a.getTipo())
                .severidad(a.getSeveridad())
                .mensaje(a.getMensaje())
                .valorMedido(a.getValorMedido())
                .umbralSuperado(a.getUmbralSuperado())
                .estado(a.getEstado())
                .createdAt(a.getCreatedAt())
                .resolvedAt(a.getResolvedAt())
                .build();
    }
}