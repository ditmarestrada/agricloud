package es.upv.ditmar.agricloud.telemetry.infrastructure.persistence.mapper;

import es.upv.ditmar.agricloud.telemetry.domain.model.DailySummary;
import es.upv.ditmar.agricloud.telemetry.infrastructure.persistence.DailySummaryJpaEntity;
import org.springframework.stereotype.Component;

@Component
public class DailySummaryMapper {

    public DailySummaryJpaEntity toJpa(DailySummary summary) {
        return DailySummaryJpaEntity.builder()
                .id(summary.getId())
                .tenantId(summary.getTenantId())
                .fincaId(summary.getFincaId())
                .parcelaId(summary.getParcelaId())
                .dayStart(summary.getDayStart())
                .humedadMedia(summary.getHumedadMedia())
                .temperaturaMedia(summary.getTemperaturaMedia())
                .lecturasRecibidas(summary.getLecturasRecibidas())
                .alertasCriticas(summary.getAlertasCriticas())
                .riegosNormales(summary.getRiegosNormales())
                .riegosUrgentes(summary.getRiegosUrgentes())
                .receivedAt(summary.getReceivedAt())
                .build();
    }

    public DailySummary toDomain(DailySummaryJpaEntity entity) {
        return new DailySummary(
                entity.getId(),
                entity.getTenantId(),
                entity.getFincaId(),
                entity.getParcelaId(),
                entity.getDayStart(),
                entity.getHumedadMedia(),
                entity.getTemperaturaMedia(),
                entity.getLecturasRecibidas(),
                entity.getAlertasCriticas(),
                entity.getRiegosNormales(),
                entity.getRiegosUrgentes(),
                entity.getReceivedAt()
        );
    }
}