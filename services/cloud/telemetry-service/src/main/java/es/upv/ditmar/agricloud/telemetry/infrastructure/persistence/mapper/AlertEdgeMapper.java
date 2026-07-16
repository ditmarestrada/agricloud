package es.upv.ditmar.agricloud.telemetry.infrastructure.persistence.mapper;

import es.upv.ditmar.agricloud.telemetry.domain.model.LecturaEdgeAlert;
import es.upv.ditmar.agricloud.telemetry.infrastructure.persistence.AlertEdgeJpaEntity;
import org.springframework.stereotype.Component;

@Component
public class AlertEdgeMapper {

    public AlertEdgeJpaEntity toJpa(LecturaEdgeAlert alert) {
        return AlertEdgeJpaEntity.builder()
                .id(alert.getId())
                .tenantId(alert.getTenantId())
                .fincaId(alert.getFincaId())
                .parcelaId(alert.getParcelaId())
                .deviceId(alert.getDeviceId())
                .tipoSensor(alert.getTipoSensor())
                .valor(alert.getValor())
                .unidad(alert.getUnidad())
                .tipoAlerta(alert.getTipoAlerta())
                .severidad(alert.getSeveridad())
                .confianza(alert.getConfianza())
                .accionTomada(alert.getAccionTomada())
                .duracionMinutos(alert.getDuracionMinutos())
                .decision(alert.getDecision())
                .occurredAt(alert.getOccurredAt())
                .receivedAt(alert.getReceivedAt())
                .build();
    }
}