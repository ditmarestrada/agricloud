package es.upv.ditmar.agricloud.farm.service;

import es.upv.ditmar.agricloud.farm.config.TenantContext;
import es.upv.ditmar.agricloud.farm.dto.FincaRequest;
import es.upv.ditmar.agricloud.farm.dto.FincaResponse;
import es.upv.ditmar.agricloud.farm.model.Finca;
import es.upv.ditmar.agricloud.farm.repository.FincaRepository;
import es.upv.ditmar.agricloud.farm.repository.ParcelaRepository;
import es.upv.ditmar.agricloud.farm.util.GeoJsonConverter;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class FincaService {

    private final FincaRepository fincaRepository;
    private final ParcelaRepository parcelaRepository;
    private final GeoJsonConverter geoJsonConverter;

    public FincaResponse create(FincaRequest request) {
        String tenantId = TenantContext.getTenantId();

        if (fincaRepository.existsByNombreAndTenantId(request.getNombre(), tenantId)) {
            throw new IllegalArgumentException("Ya existe una finca con ese nombre");
        }

        Finca finca = Finca.builder()
                .tenantId(tenantId)
                .nombre(request.getNombre())
                .descripcion(request.getDescripcion())
                .ubicacion(request.getUbicacion())
                .poligono(geoJsonConverter.toPolygon(request.getPoligono()))
                .build();

        return toResponse(fincaRepository.save(finca));
    }

    public List<FincaResponse> findAll() {
        String tenantId = TenantContext.getTenantId();
        return fincaRepository.findAllByTenantId(tenantId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    public FincaResponse findById(String fincaId) {
        String tenantId = TenantContext.getTenantId();
        return fincaRepository.findByIdAndTenantId(fincaId, tenantId)
                .map(this::toResponse)
                .orElseThrow(() -> new jakarta.persistence.EntityNotFoundException(
                        "Finca no encontrada: " + fincaId));
    }

    public FincaResponse update(String fincaId, FincaRequest request) {
        String tenantId = TenantContext.getTenantId();

        Finca finca = fincaRepository.findByIdAndTenantId(fincaId, tenantId)
                .orElseThrow(() -> new jakarta.persistence.EntityNotFoundException(
                        "Finca no encontrada: " + fincaId));

        if (fincaRepository.existsByNombreAndTenantIdAndIdNot(
                request.getNombre(), tenantId, fincaId)) {
            throw new IllegalArgumentException("Ya existe una finca con ese nombre");
        }

        finca.setNombre(request.getNombre());
        finca.setDescripcion(request.getDescripcion());
        finca.setUbicacion(request.getUbicacion());
        finca.setPoligono(geoJsonConverter.toPolygon(request.getPoligono()));

        return toResponse(fincaRepository.save(finca));
    }

    @Transactional
    public void delete(String fincaId) {
        String tenantId = TenantContext.getTenantId();

        Finca finca = fincaRepository.findByIdAndTenantId(fincaId, tenantId)
                .orElseThrow(() -> new jakarta.persistence.EntityNotFoundException(
                        "Finca no encontrada: " + fincaId));

        parcelaRepository.deleteAllByFincaIdAndTenantId(fincaId, tenantId);
        fincaRepository.delete(finca);
    }

    private FincaResponse toResponse(Finca finca) {
        return FincaResponse.builder()
                .id(finca.getId())
                .tenantId(finca.getTenantId())
                .nombre(finca.getNombre())
                .descripcion(finca.getDescripcion())
                .ubicacion(finca.getUbicacion())
                .poligono(geoJsonConverter.toGeoJson(finca.getPoligono()))
                .createdAt(finca.getCreatedAt())
                .updatedAt(finca.getUpdatedAt())
                .build();
    }
}