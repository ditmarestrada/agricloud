package es.upv.ditmar.agricloud.aimodel.controller;

import es.upv.ditmar.agricloud.aimodel.config.TenantContext;
import es.upv.ditmar.agricloud.aimodel.dto.ActivateModelResponse;
import es.upv.ditmar.agricloud.aimodel.dto.AiModelResponse;
import es.upv.ditmar.agricloud.aimodel.dto.AiModelUploadRequest;
import es.upv.ditmar.agricloud.aimodel.service.AiModelService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/models")
@RequiredArgsConstructor
public class AiModelController {

    private final AiModelService aiModelService;

    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<AiModelResponse> upload(
            @RequestPart("file") MultipartFile file,
            @RequestPart("data") @Valid AiModelUploadRequest request) {

        String tenantId = TenantContext.getTenantId();
        AiModelResponse response = aiModelService.upload(tenantId, file, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping
    public ResponseEntity<List<AiModelResponse>> findAll() {
        String tenantId = TenantContext.getTenantId();
        return ResponseEntity.ok(aiModelService.findAll(tenantId));
    }

    @GetMapping("/{id}")
    public ResponseEntity<AiModelResponse> findById(@PathVariable String id) {
        String tenantId = TenantContext.getTenantId();
        return ResponseEntity.ok(aiModelService.findById(id, tenantId));
    }

    @GetMapping("/active")
    public ResponseEntity<AiModelResponse> findActive() {
        String tenantId = TenantContext.getTenantId();
        return ResponseEntity.ok(aiModelService.findActive(tenantId));
    }

    @PostMapping("/{id}/activate")
    public ResponseEntity<ActivateModelResponse> activate(@PathVariable String id) {
        String tenantId = TenantContext.getTenantId();
        return ResponseEntity.ok(aiModelService.activate(id, tenantId));
    }

    @GetMapping("/{id}/download")
    public ResponseEntity<byte[]> download(@PathVariable String id) {
        String tenantId = TenantContext.getTenantId();
        byte[] fileBytes = aiModelService.download(id, tenantId);

        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"model-" + id + ".tflite\"")
                .body(fileBytes);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable String id) {
        String tenantId = TenantContext.getTenantId();
        aiModelService.delete(id, tenantId);
        return ResponseEntity.noContent().build();
    }
}