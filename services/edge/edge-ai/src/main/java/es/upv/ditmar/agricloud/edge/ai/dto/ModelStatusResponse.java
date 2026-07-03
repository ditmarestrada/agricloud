package es.upv.ditmar.agricloud.edge.ai.dto;

import lombok.Builder;
import lombok.Data;

import java.time.Instant;

@Data
@Builder
public class ModelStatusResponse {
    private String version;
    private String filePath;
    private Instant loadedAt;
    private Long inferenceCount;
    private Boolean fallbackActivo;
}