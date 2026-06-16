package es.upv.ditmar.agricloud.alert.dto;

import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class AlertPageResponse {
    private List<AlertResponse> content;
    private long totalElements;
    private int totalPages;
    private int page;
    private int size;
}