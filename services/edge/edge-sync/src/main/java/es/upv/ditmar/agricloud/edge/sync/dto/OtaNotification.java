package es.upv.ditmar.agricloud.edge.sync.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class OtaNotification {
    private String modelId;
    private String version;
    private String downloadUrl;
    private String checksum;
    private String timestamp;
}