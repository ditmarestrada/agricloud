package es.upv.ditmar.agricloud.edge.ai.tflite;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.File;

@Slf4j
@Component
public class TfliteModelLoader {

    @Value("${tflite.model-path}")
    private String modelPath;

    private boolean modelDisponible = false;

    public boolean isModelDisponible() {
        return modelDisponible;
    }

    public String getModelPath() {
        return modelPath;
    }

    public void setModelPath(String modelPath) {
        this.modelPath = modelPath;
    }

    /**
     * Verifica si el archivo del modelo existe en disco.
     * En Fase 4 aquí se inicializaría el Interpreter de TFLite.
     */
    public boolean load() {
        File modelFile = new File(modelPath);
        if (modelFile.exists() && modelFile.canRead()) {
            modelDisponible = true;
            log.info("Modelo TFLite encontrado en {}", modelPath);
        } else {
            modelDisponible = false;
            log.warn("Modelo TFLite no encontrado en {} — usando fallback heurístico", modelPath);
        }
        return modelDisponible;
    }
}