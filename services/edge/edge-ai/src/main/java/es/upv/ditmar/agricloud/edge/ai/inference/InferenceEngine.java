package es.upv.ditmar.agricloud.edge.ai.inference;

import ai.onnxruntime.OnnxTensor;
import ai.onnxruntime.OrtEnvironment;
import ai.onnxruntime.OrtException;
import ai.onnxruntime.OrtSession;
import es.upv.ditmar.agricloud.edge.ai.model.DecisionRiego;
import es.upv.ditmar.agricloud.edge.ai.model.TipoSensor;
import es.upv.ditmar.agricloud.edge.ai.onnx.ModelManagementService;
import es.upv.ditmar.agricloud.edge.ai.onnx.OnnxModelLoader;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Collections;

@Slf4j
@Component
@RequiredArgsConstructor
public class InferenceEngine {

    private static final String INPUT_NAME = "keras_tensor";
    private static final String OUTPUT_NAME = "output_0";

    private final ModelManagementService modelManagementService;
    private final OnnxModelLoader onnxModelLoader;
    private final OrtEnvironment env = OrtEnvironment.getEnvironment();

    @Value("${onnx.inference-threshold:0.7}")
    private double inferenceThreshold;

    private static final double HUMEDAD_CRITICO = 20.0;
    private static final double HUMEDAD_REGAR   = 35.0;
    private static final double TEMP_CRITICO    = 38.0;

    private static final int DURACION_CRITICO = 30;
    private static final int DURACION_REGAR   = 20;

    public IrrigationResult run(double valor, TipoSensor tipoSensor) {
        modelManagementService.incrementInferenceCount();

        if (modelManagementService.isFallbackActivo()) {
            log.warn("fallbackActivo=true");
            return fallback(valor, tipoSensor);
        }

        OrtSession session = onnxModelLoader.getSession();
        if (session == null) {
            log.warn("fallbackActivo=false pero session es null — usando fallback por seguridad");
            return fallback(valor, tipoSensor);
        }

        float[][] input = {{
                (float) valor,
                (float) tipoSensor.ordinal(),
                (float) Instant.now().atZone(ZoneOffset.UTC).getHour(),
                0.0f
        }};

        try (OnnxTensor inputTensor = OnnxTensor.createTensor(env, input);
             OrtSession.Result result = session.run(Collections.singletonMap(INPUT_NAME, inputTensor))) {

            float[][] output = (float[][]) result.get(OUTPUT_NAME)
                    .orElseThrow(() -> new OrtException("No se encontró la salida " + OUTPUT_NAME))
                    .getValue();

            int maxIdx = argmax(output[0]);
            double confianza = output[0][maxIdx];

            if (confianza < inferenceThreshold) {
                log.debug("Confianza del modelo {} por debajo del umbral {} — usando fallback",
                        confianza, inferenceThreshold);
                return fallback(valor, tipoSensor);
            }

            DecisionRiego decision = DecisionRiego.values()[maxIdx];
            log.info("Inferencia ONNX — tipoSensor={} valor={} decision={} confianza={}",
                    tipoSensor, valor, decision, confianza);
            return new IrrigationResult(decision, confianza, estimarDuracion(decision));

        } catch (OrtException e) {
            log.error("Error ejecutando inferencia ONNX — usando fallback: {}", e.getMessage());
            return fallback(valor, tipoSensor);
        }
    }

    private int argmax(float[] valores) {
        int maxIdx = 0;
        for (int i = 1; i < valores.length; i++) {
            if (valores[i] > valores[maxIdx]) {
                maxIdx = i;
            }
        }
        return maxIdx;
    }

    private int estimarDuracion(DecisionRiego decision) {
        return switch (decision) {
            case CRITICO -> DURACION_CRITICO;
            case REGAR -> DURACION_REGAR;
            case NO_REGAR -> 0;
        };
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