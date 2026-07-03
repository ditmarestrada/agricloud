package es.upv.ditmar.agricloud.edge.sync.ota;

import es.upv.ditmar.agricloud.edge.sync.model.TipoSync;
import es.upv.ditmar.agricloud.edge.sync.service.SyncLogService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.io.FileOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.util.HexFormat;

@Slf4j
@Component
@RequiredArgsConstructor
public class OtaDownloader {

    private final SyncLogService syncLogService;
    private final RestTemplate restTemplate;

    @Value("${ota.models-path:/models}")
    private String modelsPath;

    /**
     * Descarga el modelo .tflite, verifica el checksum SHA-256
     * y lo guarda en disco.
     *
     * @return ruta local del archivo descargado, o null si falla
     */
    public String download(String downloadUrl, String version, String expectedChecksum) {
        var syncLog = syncLogService.iniciar(TipoSync.OTA,
                "Descargando modelo version=" + version);

        try {
            // Descargar bytes
            byte[] modelBytes = restTemplate.getForObject(downloadUrl, byte[].class);
            if (modelBytes == null || modelBytes.length == 0) {
                syncLogService.fallar(syncLog, "Respuesta vacía al descargar modelo");
                return null;
            }

            // Verificar checksum SHA-256
            String actualChecksum = calcularChecksum(modelBytes);
            String expectedHash = expectedChecksum.replace("sha256:", "");

            if (!actualChecksum.equalsIgnoreCase(expectedHash)) {
                syncLogService.fallar(syncLog,
                        "Checksum inválido — esperado=" + expectedHash
                                + " actual=" + actualChecksum);
                log.error("OTA — checksum inválido para version={}", version);
                return null;
            }

            // Guardar en disco
            Path dir = Paths.get(modelsPath);
            Files.createDirectories(dir);
            String fileName = "irrigation-" + version + ".tflite";
            Path filePath = dir.resolve(fileName);

            try (FileOutputStream fos = new FileOutputStream(filePath.toFile())) {
                fos.write(modelBytes);
            }

            log.info("Modelo descargado y verificado — path={}", filePath);
            syncLogService.completar(syncLog, 1);
            return filePath.toString();

        } catch (Exception e) {
            syncLogService.fallar(syncLog, e.getMessage());
            log.error("Error descargando modelo OTA: {}", e.getMessage());
            return null;
        }
    }

    private String calcularChecksum(byte[] data) throws Exception {
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        byte[] hash = digest.digest(data);
        return HexFormat.of().formatHex(hash);
    }
}