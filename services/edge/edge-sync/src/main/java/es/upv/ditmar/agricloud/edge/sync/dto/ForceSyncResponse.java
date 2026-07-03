package es.upv.ditmar.agricloud.edge.sync.dto;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class ForceSyncResponse {
    private int alertasEnviadas;
    private int agregadosEnviados;
    private int resumenesEnviados;
}