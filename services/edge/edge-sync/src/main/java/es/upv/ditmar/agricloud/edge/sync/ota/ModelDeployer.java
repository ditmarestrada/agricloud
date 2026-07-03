package es.upv.ditmar.agricloud.edge.sync.ota;

import es.upv.ditmar.agricloud.edge.sync.model.TipoSync;
import es.upv.ditmar.agricloud.edge.sync.service.SyncLogService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

@Slf4j
@Component
@RequiredArgsConstructor
public class ModelDeployer {

    private final SyncLogService syncLogService;
    private final RestTemplate restTemplate;

    @Value("${ota.edge-ai-url:http://localhost:9082}")
    private String edgeAiUrl;

    public void deploy(String localPath, String version) {
        var syncLog = syncLogService.iniciar(TipoSync.OTA,
                "Desplegando modelo version=" + version);
        try {
            // Llamar a Edge AI para recargar el modelo
            String reloadUrl = edgeAiUrl + "/api/edge/ai/model/reload"
                    + "?modelPath=" + localPath
                    + "&version=" + version;

            restTemplate.postForObject(reloadUrl, null, String.class);

            syncLogService.completar(syncLog, 1);
            log.info("Modelo desplegado en Edge AI — version={} path={}", version, localPath);

        } catch (Exception e) {
            syncLogService.fallar(syncLog, e.getMessage());
            log.error("Error desplegando modelo en Edge AI: {}", e.getMessage());
        }
    }
}