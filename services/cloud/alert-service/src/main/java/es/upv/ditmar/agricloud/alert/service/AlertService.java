package es.upv.ditmar.agricloud.alert.service;

import com.github.f4b6a3.ulid.UlidCreator;
import es.upv.ditmar.agricloud.alert.dto.AlertNotification;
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
    public void create(String id,
                       String tenantId,
                       String fincaId,
                       String parcelaId,
                       String deviceId,
                       TipoSensor tipoSensor,
                       AlertType tipoAlerta,
                       Severidad severidad,
                       Double valorMedido,
                       String unidad,
                       Double confianza,
                       String accionTomada,
                       Integer duracionMinutos,
                       String decision,
                       Instant occurredAt) {

        boolean yaExiste = alertRepository.existsByDeviceIdAndTipoAlertaAndEstadoAndTenantId(
                deviceId, tipoAlerta, EstadoAlerta.ACTIVA, tenantId);

        if (yaExiste) {
            log.debug("Alerta duplicada ignorada device={} tipoAlerta={}", deviceId, tipoAlerta);
            return;
        }
        

        Alert alert = Alert.builder()
                .id(id != null ? id : UlidCreator.getUlid().toString())
                .tenantId(tenantId)
                .fincaId(fincaId)
                .parcelaId(parcelaId)
                .deviceId(deviceId)
                .tipoSensor(tipoSensor)
                .tipoAlerta(tipoAlerta)
                .severidad(severidad)
                .valorMedido(valorMedido)
                .unidad(unidad)
                .confianza(confianza)
                .accionTomada(accionTomada)
                .duracionMinutos(duracionMinutos)
                .decision(decision)
                .mensaje("Alerta de riego recibida desde el edge")
                .estado(EstadoAlerta.ACTIVA)
                .occurredAt(occurredAt)
                .build();

        Alert saved = alertRepository.save(alert);
        log.info("Alerta creada id={} tipoAlerta={} severidad={}", saved.getId(), saved.getTipoAlerta(), saved.getSeveridad());

        webSocketPublisher.publish(tenantId, AlertNotification.builder()
                .id(saved.getId())
                .fincaId(saved.getFincaId())
                .parcelaId(saved.getParcelaId())
                .deviceId(saved.getDeviceId())
                .tipoSensor(saved.getTipoSensor())
                .tipoAlerta(saved.getTipoAlerta())
                .severidad(saved.getSeveridad())
                .mensaje(saved.getMensaje())
                .occurredAt(saved.getOccurredAt())
                .build());
    }

    public Page<AlertResponse> findByFilters(String tenantId, String fincaId, String parcelaId,
                                             String deviceId, Severidad severidad, EstadoAlerta estado,
                                             Instant desde, Instant hasta,
                                             int page, int size) {

        return alertRepository.findByFilters(
                        tenantId, fincaId, parcelaId, deviceId, severidad, estado, desde, hasta,
                        PageRequest.of(page, size))
                .map(this::toResponse);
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
                .tipoSensor(a.getTipoSensor())
                .tipoAlerta(a.getTipoAlerta())
                .severidad(a.getSeveridad())
                .mensaje(a.getMensaje())
                .valorMedido(a.getValorMedido())
                .unidad(a.getUnidad())
                .confianza(a.getConfianza())
                .accionTomada(a.getAccionTomada())
                .duracionMinutos(a.getDuracionMinutos())
                .decision(a.getDecision())
                .estado(a.getEstado())
                .occurredAt(a.getOccurredAt())
                .resolvedAt(a.getResolvedAt())
                .build();
    }
}