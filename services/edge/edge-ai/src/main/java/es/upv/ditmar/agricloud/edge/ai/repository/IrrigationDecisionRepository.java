package es.upv.ditmar.agricloud.edge.ai.repository;

import es.upv.ditmar.agricloud.edge.ai.model.DecisionRiego;
import es.upv.ditmar.agricloud.edge.ai.model.IrrigationDecision;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;

public interface IrrigationDecisionRepository extends JpaRepository<IrrigationDecision, String> {

    long countByParcelaIdAndDecisionAndOccurredAtBetween(
            String parcelaId, DecisionRiego decision,
            Instant desde, Instant hasta);

    long countByParcelaIdAndOccurredAtBetween(
            String parcelaId, Instant desde, Instant hasta);
}