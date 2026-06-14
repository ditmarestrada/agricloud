package es.upv.ditmar.agricloud.telemetry.infrastructure.persistence;

import es.upv.ditmar.agricloud.telemetry.application.dto.HistoricoDto;
import es.upv.ditmar.agricloud.telemetry.application.dto.UltimoValorDto;
import es.upv.ditmar.agricloud.telemetry.domain.model.LecturaSensor;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class LecturaMapper {

    public LecturaEntity toEntity(LecturaSensor lectura) {
        return LecturaEntity.builder()
                .id(lectura.getId())
                .tenantId(lectura.getTenantId())
                .deviceId(lectura.getDeviceId())
                .parcelaId(lectura.getParcelaId())
                .fincaId(lectura.getFincaId())
                .tipo(lectura.getTipo())
                .agregado(lectura.getAgregado())
                .valor(lectura.getValor())
                .unidad(lectura.getUnidad())
                .timestamp(lectura.getTimestamp())
                .receivedAt(lectura.getReceivedAt())
                .build();
    }

    public UltimoValorDto toUltimoValorDto(LecturaEntity entity) {
        return UltimoValorDto.builder()
                .deviceId(entity.getDeviceId())
                .tipo(entity.getTipo())
                .valor(entity.getValor())
                .unidad(entity.getUnidad())
                .timestamp(entity.getTimestamp())
                .receivedAt(entity.getReceivedAt())
                .build();
    }

    public HistoricoDto toHistoricoDto(String deviceId, List<LecturaEntity> entities) {
        List<HistoricoDto.PuntoHistorico> puntos = entities.stream()
                .map(e -> HistoricoDto.PuntoHistorico.builder()
                        .valor(e.getValor())
                        .timestamp(e.getTimestamp())
                        .build())
                .toList();

        return HistoricoDto.builder()
                .deviceId(deviceId)
                .tipo(entities.isEmpty() ? null : entities.get(0).getTipo())
                .lecturas(puntos)
                .build();
    }
}
