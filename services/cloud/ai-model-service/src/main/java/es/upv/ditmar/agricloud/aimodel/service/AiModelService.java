package es.upv.ditmar.agricloud.aimodel.service;

import es.upv.ditmar.agricloud.aimodel.dto.ActivateModelResponse;
import es.upv.ditmar.agricloud.aimodel.dto.AiModelResponse;
import es.upv.ditmar.agricloud.aimodel.dto.AiModelUploadRequest;
import es.upv.ditmar.agricloud.aimodel.model.AiModel;
import es.upv.ditmar.agricloud.aimodel.model.ModelEstado;
import es.upv.ditmar.agricloud.aimodel.repository.AiModelRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.Instant;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class AiModelService {

    private final AiModelRepository aiModelRepository;
    private final ModelStorageService storageService;
    private final OtaDistributionService otaDistributionService;

    @Transactional
    public AiModelResponse upload(String tenantId, MultipartFile file, AiModelUploadRequest request) {
        if (!storageService.isTfliteFile(file)) {
            throw new IllegalArgumentException("El archivo debe ser .tflite");
        }
        if (aiModelRepository.existsByTenantIdAndVersion(tenantId, request.getVersion())) {
            throw new IllegalStateException("Ya existe un modelo con la versión: " + request.getVersion());
        }

        try {
            String checksum = storageService.calculateChecksum(file);
            String filePath = storageService.store(file, tenantId, request.getVersion());

            AiModel model = AiModel.builder()
                    .tenantId(tenantId)
                    .version(request.getVersion())
                    .nombre(request.getNombre())
                    .descripcion(request.getDescripcion())
                    .filePath(filePath)
                    .fileSize(file.getSize())
                    .checksum(checksum)
                    .build();

            AiModel saved = aiModelRepository.save(model);
            log.info("Modelo subido. Tenant: {} Version: {}", tenantId, request.getVersion());
            return toResponse(saved);

        } catch (Exception e) {
            throw new RuntimeException("Error guardando el modelo: " + e.getMessage(), e);
        }
    }

    public List<AiModelResponse> findAll(String tenantId) {
        return aiModelRepository.findByTenantIdOrderByCreatedAtDesc(tenantId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    public AiModelResponse findById(String id, String tenantId) {
        return aiModelRepository.findByIdAndTenantId(id, tenantId)
                .map(this::toResponse)
                .orElseThrow(() -> new jakarta.persistence.EntityNotFoundException("Modelo no encontrado: " + id));
    }

    public AiModelResponse findActive(String tenantId) {
        return aiModelRepository.findFirstByTenantIdAndEstado(tenantId, ModelEstado.ACTIVO)
                .map(this::toResponse)
                .orElseThrow(() -> new jakarta.persistence.EntityNotFoundException("No hay modelo activo para el tenant"));
    }

    @Transactional
    public ActivateModelResponse activate(String id, String tenantId) {
        AiModel model = aiModelRepository.findByIdAndTenantId(id, tenantId)
                .orElseThrow(() -> new jakarta.persistence.EntityNotFoundException("Modelo no encontrado: " + id));

        // Depreca el modelo activo anterior si existe
        aiModelRepository.findFirstByTenantIdAndEstado(tenantId, ModelEstado.ACTIVO)
                .ifPresent(anterior -> {
                    anterior.setEstado(ModelEstado.DEPRECADO);
                    aiModelRepository.save(anterior);
                    log.info("Modelo deprecado: {}", anterior.getVersion());
                });

        // Activa el nuevo modelo
        model.setEstado(ModelEstado.ACTIVO);
        model.setActivatedAt(Instant.now());
        aiModelRepository.save(model);

        // Notifica al edge via MQTT OTA
        boolean otaNotified = otaDistributionService.notify(
                tenantId, model.getId(), model.getVersion(), model.getChecksum());

        log.info("Modelo activado. Tenant: {} Version: {} OTA: {}", tenantId, model.getVersion(), otaNotified);

        return ActivateModelResponse.builder()
                .id(model.getId())
                .version(model.getVersion())
                .estado(model.getEstado())
                .activatedAt(model.getActivatedAt())
                .otaNotified(otaNotified)
                .build();
    }

    public byte[] download(String id, String tenantId) {
        AiModel model = aiModelRepository.findByIdAndTenantId(id, tenantId)
                .orElseThrow(() -> new jakarta.persistence.EntityNotFoundException("Modelo no encontrado: " + id));
        try {
            return storageService.load(model.getFilePath());
        } catch (Exception e) {
            throw new RuntimeException("Error descargando el modelo: " + e.getMessage(), e);
        }
    }

    @Transactional
    public void delete(String id, String tenantId) {
        AiModel model = aiModelRepository.findByIdAndTenantId(id, tenantId)
                .orElseThrow(() -> new jakarta.persistence.EntityNotFoundException("Modelo no encontrado: " + id));

        if (model.getEstado() == ModelEstado.ACTIVO) {
            throw new IllegalStateException("No se puede eliminar un modelo ACTIVO");
        }

        try {
            storageService.delete(model.getFilePath());
        } catch (Exception e) {
            log.warn("No se pudo eliminar el archivo del modelo: {}", model.getFilePath());
        }

        aiModelRepository.delete(model);
        log.info("Modelo eliminado. ID: {} Version: {}", id, model.getVersion());
    }

    private AiModelResponse toResponse(AiModel model) {
        return AiModelResponse.builder()
                .id(model.getId())
                .tenantId(model.getTenantId())
                .version(model.getVersion())
                .nombre(model.getNombre())
                .descripcion(model.getDescripcion())
                .fileSize(model.getFileSize())
                .checksum(model.getChecksum())
                .estado(model.getEstado())
                .createdAt(model.getCreatedAt())
                .activatedAt(model.getActivatedAt())
                .build();
    }
}