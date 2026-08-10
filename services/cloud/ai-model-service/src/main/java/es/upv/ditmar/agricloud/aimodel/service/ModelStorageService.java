package es.upv.ditmar.agricloud.aimodel.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

@Slf4j
@Service
public class ModelStorageService {

    @Value("${models.storage.path:/app/models}")
    private String storagePath;

    public String store(MultipartFile file, String tenantId, String version) throws IOException {
        Path tenantDir = Paths.get(storagePath, tenantId);
        Files.createDirectories(tenantDir);

        String filename = version + ".onnx";
        Path destination = tenantDir.resolve(filename);

        Files.copy(file.getInputStream(), destination, StandardCopyOption.REPLACE_EXISTING);
        log.info("Modelo guardado en: {}", destination);

        return destination.toString();
    }

    public String calculateChecksum(MultipartFile file) throws IOException, NoSuchAlgorithmException {
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        try (InputStream is = file.getInputStream()) {
            byte[] buffer = new byte[8192];
            int read;
            while ((read = is.read(buffer)) != -1) {
                digest.update(buffer, 0, read);
            }
        }
        byte[] hash = digest.digest();
        StringBuilder hex = new StringBuilder();
        for (byte b : hash) {
            hex.append(String.format("%02x", b));
        }
        return "sha256:" + hex;
    }

    public byte[] load(String filePath) throws IOException {
        return Files.readAllBytes(Paths.get(filePath));
    }

    public void delete(String filePath) throws IOException {
        Files.deleteIfExists(Paths.get(filePath));
        log.info("Modelo eliminado: {}", filePath);
    }
    
    public boolean isOnnxFile(MultipartFile file) {
        String filename = file.getOriginalFilename();
        return filename != null && filename.toLowerCase().endsWith(".onnx");
    }
}