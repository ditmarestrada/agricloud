package es.upv.ditmar.agricloud.telemetry.application.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DailySummaryDto {
    private String id;
    private String tenantId;
    private String fincaId;
    private String parcelaId;
    private Instant dayStart;
    private Double humedadMedia;
    private Double temperaturaMedia;
    private Integer lecturasRecibidas;
    private Integer alertasCriticas;
    private Integer riegosNormales;
    private Integer riegosUrgentes;
    private Instant receivedAt;
}