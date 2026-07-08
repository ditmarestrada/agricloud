package es.upv.ditmar.agricloud.telemetry.application.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ParcelaSummaryDto {
    private String parcelaId;
    private List<LatestHourlyDto> sensores;
    private DailySummaryDto resumenHoy;
}