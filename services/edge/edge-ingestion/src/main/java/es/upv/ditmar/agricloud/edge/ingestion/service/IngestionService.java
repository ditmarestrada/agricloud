package es.upv.ditmar.agricloud.edge.ingestion.service;

import es.upv.ditmar.agricloud.edge.ingestion.dto.EdgeStatsResponse;
import es.upv.ditmar.agricloud.edge.ingestion.dto.InternalReadingEvent;
import es.upv.ditmar.agricloud.edge.ingestion.dto.SensorReadingDto;
import es.upv.ditmar.agricloud.edge.ingestion.dto.SensorReadingResponse;
import es.upv.ditmar.agricloud.edge.ingestion.model.SensorReading;
import es.upv.ditmar.agricloud.edge.ingestion.model.SyncEstado;
import es.upv.ditmar.agricloud.edge.ingestion.model.TipoSensor;
import es.upv.ditmar.agricloud.edge.ingestion.mqtt.InternalEventPublisher;
import es.upv.ditmar.agricloud.edge.ingestion.repository.SensorReadingRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class IngestionService {

    private final SensorReadingRepository repository;
    private final ValidationService validationService;
    private final InternalEventPublisher internalEventPublisher;

    @Transactional
    public void ingest(String tenantId, String fincaId, String parcelaId,
                       String deviceId, TipoSensor tipoSensor, SensorReadingDto dto) {

        if (!validationService.isValid(tipoSensor, dto.getValor())) {
            log.warn("Lectura descartada — fuera de rango: device={} tipo={} valor={}",
                    deviceId, tipoSensor, dto.getValor());
            return;
        }

        SensorReading reading = SensorReading.builder()
                .tenantId(tenantId)
                .fincaId(fincaId)
                .parcelaId(parcelaId)
                .deviceId(deviceId)
                .tipoSensor(tipoSensor)
                .valor(dto.getValor())
                .unidad(dto.getUnidad())
                .occurredAt(dto.getOccurredAt())
                .build();

        SensorReading saved = repository.save(reading);
        log.debug("Lectura persistida id={} device={} tipo={} valor={}",
                saved.getId(), deviceId, tipoSensor, dto.getValor());

        // Publicar evento interno DESPUÉS de persistir
        InternalReadingEvent event = InternalReadingEvent.builder()
                .tenantId(tenantId)
                .fincaId(fincaId)
                .parcelaId(parcelaId)
                .deviceId(deviceId)
                .tipoSensor(tipoSensor)
                .valor(dto.getValor())
                .unidad(dto.getUnidad())
                .occurredAt(saved.getOccurredAt())
                .build();

        internalEventPublisher.publish(event);
    }

    public Page<SensorReadingResponse> findByFilters(String parcelaId, String deviceId,
                                                     TipoSensor tipoSensor, SyncEstado syncEstado,
                                                     Instant desde, Instant hasta,
                                                     int page, int size) {
        return repository.findByFilters(parcelaId, deviceId, tipoSensor, syncEstado,
                        desde, hasta, PageRequest.of(page, size))
                .map(this::toResponse);
    }

    public List<SensorReadingResponse> findPending() {
        return repository.findBySyncEstadoOrderByOccurredAtAsc(SyncEstado.PENDIENTE)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public int markAsSynced(List<String> ids) {
        int marcadas = repository.markAsSynced(ids);
        log.info("Marcadas {} lecturas como SINCRONIZADO", marcadas);
        return marcadas;
    }

    public EdgeStatsResponse getStats() {
        long total = repository.count();
        long pendientes = repository.countBySyncEstado(SyncEstado.PENDIENTE);
        Instant ultimaLectura = repository.findTopByOrderByOccurredAtDesc()
                .map(SensorReading::getOccurredAt)
                .orElse(null);

        Map<String, Long> porTipo = Arrays.stream(TipoSensor.values())
                .collect(Collectors.toMap(
                        Enum::name,
                        repository::countByTipoSensor
                ));

        return EdgeStatsResponse.builder()
                .totalLecturas(total)
                .pendientesSincronizacion(pendientes)
                .ultimaLectura(ultimaLectura)
                .lecturasPorTipo(porTipo)
                .build();
    }

    private SensorReadingResponse toResponse(SensorReading r) {
        return SensorReadingResponse.builder()
                .id(r.getId())
                .tenantId(r.getTenantId())
                .fincaId(r.getFincaId())
                .parcelaId(r.getParcelaId())
                .deviceId(r.getDeviceId())
                .tipoSensor(r.getTipoSensor())
                .valor(r.getValor())
                .unidad(r.getUnidad())
                .occurredAt(r.getOccurredAt())
                .createdAt(r.getCreatedAt())
                .syncEstado(r.getSyncEstado())
                .build();
    }
}