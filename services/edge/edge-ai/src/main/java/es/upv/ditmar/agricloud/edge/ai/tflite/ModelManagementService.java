package es.upv.ditmar.agricloud.edge.ai.tflite;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import jakarta.annotation.PostConstruct;
import java.time.Instant;
import java.util.concurrent.atomic.AtomicLong;

@Slf4j
@Service
@RequiredArgsConstructor
public class ModelManagementService {

    private final TfliteModelLoader modelLoader;

    @Value("${tflite.model-path}")
    private String modelPath;

    private String version = "v1.0.0";
    private Instant loadedAt;
    private final AtomicLong inferenceCount = new AtomicLong(0);

    @PostConstruct
    public void init() {
        modelLoader.load();
        loadedAt = Instant.now();
        log.info("ModelManagementService iniciado — fallbackActivo={}",
                !modelLoader.isModelDisponible());
    }

    public void reload(String newModelPath, String newVersion) {
        modelLoader.setModelPath(newModelPath);
        boolean cargado = modelLoader.load();
        if (cargado) {
            this.version = newVersion;
            this.loadedAt = Instant.now();
            this.inferenceCount.set(0);
            log.info("Modelo recargado — version={} path={}", newVersion, newModelPath);
        } else {
            log.error("Error recargando modelo — mantiene versión anterior {}", version);
        }
    }

    public void incrementInferenceCount() {
        inferenceCount.incrementAndGet();
    }

    public String getVersion() { return version; }
    public String getModelPath() { return modelLoader.getModelPath(); }
    public Instant getLoadedAt() { return loadedAt; }
    public Long getInferenceCount() { return inferenceCount.get(); }
    public Boolean isFallbackActivo() { return !modelLoader.isModelDisponible(); }
}
