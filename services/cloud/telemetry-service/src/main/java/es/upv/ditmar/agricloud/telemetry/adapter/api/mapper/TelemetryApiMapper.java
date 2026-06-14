package es.upv.ditmar.agricloud.telemetry.adapter.api.mapper;

import es.upv.ditmar.agricloud.telemetry.adapter.api.dto.response.HistoricoResponse;
import es.upv.ditmar.agricloud.telemetry.adapter.api.dto.response.ResumenParcelaResponse;
import es.upv.ditmar.agricloud.telemetry.adapter.api.dto.response.UltimoValorResponse;
import es.upv.ditmar.agricloud.telemetry.application.dto.HistoricoDto;
import es.upv.ditmar.agricloud.telemetry.application.dto.ResumenParcelaDto;
import es.upv.ditmar.agricloud.telemetry.application.dto.UltimoValorDto;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class TelemetryApiMapper {

    public UltimoValorResponse toUltimoValorResponse(UltimoValorDto dto) {
        return UltimoValorResponse.builder()
                .deviceId(dto.getDeviceId())
                .tipo(dto.getTipo() != null ? dto.getTipo().name() : null)
                .valor(dto.getValor())
                .unidad(dto.getUnidad())
                .timestamp(dto.getTimestamp())
                .receivedAt(dto.getReceivedAt())
                .build();
    }

    public HistoricoResponse toHistoricoResponse(HistoricoDto dto) {
        List<HistoricoResponse.PuntoResponse> puntos = dto.getLecturas().stream()
                .map(p -> HistoricoResponse.PuntoResponse.builder()
                        .valor(p.getValor())
                        .timestamp(p.getTimestamp())
                        .build())
                .toList();

        return HistoricoResponse.builder()
                .deviceId(dto.getDeviceId())
                .tipo(dto.getTipo() != null ? dto.getTipo().name() : null)
                .lecturas(puntos)
                .build();
    }

    public ResumenParcelaResponse toResumenParcelaResponse(ResumenParcelaDto dto) {
        List<UltimoValorResponse> sensores = dto.getSensores().stream()
                .map(this::toUltimoValorResponse)
                .toList();

        return ResumenParcelaResponse.builder()
                .parcelaId(dto.getParcelaId())
                .sensores(sensores)
                .build();
    }
}
