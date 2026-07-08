package es.upv.ditmar.agricloud.telemetry.infrastructure.persistence.mapper;

import es.upv.ditmar.agricloud.telemetry.domain.model.HourlyAggregate;
import es.upv.ditmar.agricloud.telemetry.infrastructure.persistence.HourlyAggregateJpaEntity;
import org.springframework.stereotype.Component;

@Component
public class HourlyAggregateMapper {

    public HourlyAggregateJpaEntity toJpa(HourlyAggregate aggregate) {
        return HourlyAggregateJpaEntity.builder()
                .id(aggregate.getId())
                .tenantId(aggregate.getTenantId())
                .fincaId(aggregate.getFincaId())
                .parcelaId(aggregate.getParcelaId())
                .tipoSensor(aggregate.getTipoSensor())
                .periodStart(aggregate.getPeriodStart())
                .valorMedio(aggregate.getValorMedio())
                .valorMinimo(aggregate.getValorMinimo())
                .valorMaximo(aggregate.getValorMaximo())
                .numLecturas(aggregate.getNumLecturas())
                .unidad(aggregate.getUnidad())
                .receivedAt(aggregate.getReceivedAt())
                .build();
    }

    public HourlyAggregate toDomain(HourlyAggregateJpaEntity entity) {
        return new HourlyAggregate(
                entity.getId(),
                entity.getTenantId(),
                entity.getFincaId(),
                entity.getParcelaId(),
                entity.getTipoSensor(),
                entity.getPeriodStart(),
                entity.getValorMedio(),
                entity.getValorMinimo(),
                entity.getValorMaximo(),
                entity.getNumLecturas(),
                entity.getUnidad(),
                entity.getReceivedAt()
        );
    }
}