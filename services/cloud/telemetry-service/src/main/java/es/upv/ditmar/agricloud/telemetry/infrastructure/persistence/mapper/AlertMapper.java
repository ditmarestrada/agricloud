package es.upv.ditmar.agricloud.telemetry.infrastructure.persistence.mapper;

import es.upv.ditmar.agricloud.telemetry.domain.model.LecturaAlert;
import es.upv.ditmar.agricloud.telemetry.infrastructure.persistence.AlertJpaEntity;
import org.springframework.stereotype.Component;

@Component
public class AlertMapper {

    public AlertJpaEntity toJpa(LecturaAlert alert) {
        return AlertJpaEntity.builder()
                .id(alert.getId())
                .tenantId(alert.getTenantId())
                .fincaId(alert.getFincaId())
                .parcelaId(alert.getParcelaId())
                .deviceId(alert.getDeviceId())
                .tipoSensor(alert.getTipoSensor())
                .valor(alert.getValor())
                .unidad(alert.getUnidad())
                .confianza(alert.getConfianza())
                .accionTomada(alert.getAccionTomada())
                .occurredAt(alert.getOccurredAt())
                .receivedAt(alert.getReceivedAt())
                .build();
    }

    public LecturaAlert toDomain(AlertJpaEntity entity) {
        return new LecturaAlert(
                entity.getId(),
                entity.getTenantId(),
                entity.getFincaId(),
                entity.getParcelaId(),
                entity.getDeviceId(),
                entity.getTipoSensor(),
                entity.getValor(),
                entity.getUnidad(),
                entity.getConfianza(),
                entity.getAccionTomada(),
                entity.getOccurredAt(),
                entity.getReceivedAt()
        );
    }
}