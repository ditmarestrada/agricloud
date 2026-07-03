package es.upv.ditmar.agricloud.edge.ai.inference;

import es.upv.ditmar.agricloud.edge.ai.model.DecisionRiego;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class IrrigationResult {
    private final DecisionRiego decision;
    private final double confianza;
    private final int duracionMinutos;
}