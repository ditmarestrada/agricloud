package es.upv.ditmar.agricloud.edge.ai.repository;

import es.upv.ditmar.agricloud.edge.ai.model.IrrigationDecision;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;

public interface IrrigationDecisionRepository extends JpaRepository<IrrigationDecision, String> {

    interface ParcelaDecisionCountProjection {
        String getParcelaId();
        String getDecision();
        Long getTotal();
    }

    @Query("""
            SELECT i.parcelaId as parcelaId, i.decision as decision, COUNT(i) as total
            FROM IrrigationDecision i
            WHERE i.occurredAt >= :desde
            AND i.occurredAt < :hasta
            GROUP BY i.parcelaId, i.decision
            """)
    List<ParcelaDecisionCountProjection> countRiegosByParcelaAndDecision(
            @Param("desde") Instant desde,
            @Param("hasta") Instant hasta);
}