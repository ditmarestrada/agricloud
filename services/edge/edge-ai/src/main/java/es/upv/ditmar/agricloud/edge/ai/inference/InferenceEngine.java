package es.upv.ditmar.agricloud.edge.ai.inference;

import es.upv.ditmar.agricloud.edge.ai.model.DecisionRiego;
import es.upv.ditmar.agricloud.edge.ai.model.TipoSensor;
import es.upv.ditmar.agricloud.edge.ai.tflite.ModelManagementService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class InferenceEngine {

    private final ModelManagementService modelManagementService;

    @Value("${tflite.inference-threshold:0.7}")
    private double inferenceThreshold;

    // Umbrales fallback heurístico
    private static final double HUMEDAD_CRITICO = 20.0;
    private static final double HUMEDAD_REGAR   = 35.0;
    private static final double TEMP_CRITICO    = 38.0;

    public IrrigationResult run(double valor, TipoSensor tipoSensor) {
        modelManagementService.incrementInferenceCount();

        if (modelManagementService.isFallbackActivo()) {
            return fallback(valor, tipoSensor);
        }

        // Fase 4 — TFLite real
        // float[][] input = {{
        //     (float) valor,
        //     (float) tipoSensor.ordinal(),
        //     (float) Instant.now().atZone(java.time.ZoneOffset.UTC).getHour(),
        //     0.0f
        // }};
        // float[][] output = new float[1][3];
        // interpreter.run(input, output);
        // int maxIdx = argmax(output[0]);
        // DecisionRiego decision = DecisionRiego.values()[maxIdx];
        // double confianza = output[0][maxIdx];
        // return new IrrigationResult(decision, confianza, estimarDuracion(output));
        
        // Por ahora usa fallback hasta que TFLite esté disponible
        return fallback(valor, tipoSensor);
    }

    private IrrigationResult fallback(double valor, TipoSensor tipoSensor) {
        log.debug("Fallback heurístico — tipoSensor={} valor={}", tipoSensor, valor);

        return switch (tipoSensor) {
            case HUMEDAD_SUELO, HUMEDAD_AIRE -> {
                if (valor < HUMEDAD_CRITICO) yield new IrrigationResult(DecisionRiego.CRITICO, 0.95, 30);
                if (valor < HUMEDAD_REGAR)   yield new IrrigationResult(DecisionRiego.REGAR, 0.80, 20);
                yield new IrrigationResult(DecisionRiego.NO_REGAR, 0.90, 0);
            }
            case TEMPERATURA -> {
                if (valor > TEMP_CRITICO) yield new IrrigationResult(DecisionRiego.CRITICO, 0.90, 15);
                yield new IrrigationResult(DecisionRiego.NO_REGAR, 0.85, 0);
            }
            case LLUVIA -> 
                    new IrrigationResult(DecisionRiego.NO_REGAR, 0.95, 0);
        };
    }
}