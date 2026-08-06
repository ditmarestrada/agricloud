package es.upv.ditmar.agricloud.edge.ai.tflite;

import ai.onnxruntime.OrtEnvironment;
import ai.onnxruntime.OrtException;
import ai.onnxruntime.OrtSession;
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
    private final OrtEnvironment env = OrtEnvironment.getEnvironment();
    private OrtSession session;

    public boolean isModelDisponible() {
        return modelDisponible;
    }

    public String getModelPath() {
        return modelPath;
    }

    public void setModelPath(String modelPath) {
        this.modelPath = modelPath;
    }

    public OrtSession getSession() {
        return session;
    }

    public boolean load() {
        File modelFile = new File(modelPath);

        if (!modelFile.exists() || !modelFile.canRead()) {
            modelDisponible = false;
            cerrarSessionSiExiste();
            log.warn("Modelo ONNX no encontrado en {} — usando fallback heurístico", modelPath);
            return false;
        }

        try {
            cerrarSessionSiExiste();
            session = env.createSession(modelPath, new OrtSession.SessionOptions());
            modelDisponible = true;
            log.info("Modelo ONNX cargado correctamente desde {}", modelPath);
            return true;
        } catch (OrtException e) {
            modelDisponible = false;
            session = null;
            log.error("Error cargando modelo ONNX en {} — usando fallback heurístico: {}",
                    modelPath, e.getMessage());
            return false;
        }
    }

    private void cerrarSessionSiExiste() {
        if (session != null) {
            try {
                session.close();
            } catch (OrtException e) {
                log.warn("Error cerrando sesión ONNX previa: {}", e.getMessage());
            }
            session = null;
        }
    }
}