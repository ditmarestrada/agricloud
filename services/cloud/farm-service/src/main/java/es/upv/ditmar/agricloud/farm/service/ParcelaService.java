package es.upv.ditmar.agricloud.farm.service;

import es.upv.ditmar.agricloud.farm.config.TenantContext;
import es.upv.ditmar.agricloud.farm.dto.ParcelaRequest;
import es.upv.ditmar.agricloud.farm.dto.ParcelaResponse;
import es.upv.ditmar.agricloud.farm.model.Parcela;
import es.upv.ditmar.agricloud.farm.repository.FincaRepository;
import es.upv.ditmar.agricloud.farm.repository.ParcelaRepository;
import es.upv.ditmar.agricloud.farm.util.GeoJsonConverter;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ParcelaService {

    private final ParcelaRepository parcelaRepository;
    private final FincaRepository fincaRepository;
    private final GeoJsonConverter geoJsonConverter;

    public ParcelaResponse create(String fincaId, ParcelaRequest request) {
        String tenantId = TenantContext.getTenantId();

        // Verificar que la finca existe y pertenece al tenant
        fincaRepository.findByIdAndTenantId(fincaId, tenantId)
                .orElseThrow(() -> new EntityNotFoundException(
                        "Finca no encontrada: " + fincaId));

        if (parcelaRepository.existsByNombreAndFincaId(request.getNombre(), fincaId)) {
            throw new IllegalArgumentException("Ya existe una parcela con ese nombre en la finca");
        }

        Parcela parcela = Parcela.builder()
                .tenantId(tenantId)
                .fincaId(fincaId)
                .nombre(request.getNombre())
                .tipoCultivo(request.getTipoCultivo())
                .poligono(geoJsonConverter.toPolygon(request.getPoligono()))
                .build();

        return toResponse(parcelaRepository.save(parcela));
    }

    public List<ParcelaResponse> findAll(String fincaId) {
        String tenantId = TenantContext.getTenantId();

        fincaRepository.findByIdAndTenantId(fincaId, tenantId)
                .orElseThrow(() -> new EntityNotFoundException(
                        "Finca no encontrada: " + fincaId));

        return parcelaRepository.findAllByFincaIdAndTenantId(fincaId, tenantId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    public ParcelaResponse findById(String fincaId, String parcelaId) {
        String tenantId = TenantContext.getTenantId();

        fincaRepository.findByIdAndTenantId(fincaId, tenantId)
                .orElseThrow(() -> new EntityNotFoundException(
                        "Finca no encontrada: " + fincaId));

        return parcelaRepository.findByIdAndFincaIdAndTenantId(parcelaId, fincaId, tenantId)
                .map(this::toResponse)
                .orElseThrow(() -> new EntityNotFoundException(
                        "Parcela no encontrada: " + parcelaId));
    }

    public ParcelaResponse update(String fincaId, String parcelaId, ParcelaRequest request) {
        String tenantId = TenantContext.getTenantId();

        fincaRepository.findByIdAndTenantId(fincaId, tenantId)
                .orElseThrow(() -> new EntityNotFoundException(
                        "Finca no encontrada: " + fincaId));

        Parcela parcela = parcelaRepository.findByIdAndFincaIdAndTenantId(
                        parcelaId, fincaId, tenantId)
                .orElseThrow(() -> new EntityNotFoundException(
                        "Parcela no encontrada: " + parcelaId));

        if (parcelaRepository.existsByNombreAndFincaIdAndIdNot(
                request.getNombre(), fincaId, parcelaId)) {
            throw new IllegalArgumentException("Ya existe una parcela con ese nombre en la finca");
        }

        parcela.setNombre(request.getNombre());
        parcela.setTipoCultivo(request.getTipoCultivo());
        parcela.setPoligono(geoJsonConverter.toPolygon(request.getPoligono()));

        return toResponse(parcelaRepository.save(parcela));
    }

    public void delete(String fincaId, String parcelaId) {
        String tenantId = TenantContext.getTenantId();

        fincaRepository.findByIdAndTenantId(fincaId, tenantId)
                .orElseThrow(() -> new EntityNotFoundException(
                        "Finca no encontrada: " + fincaId));

        Parcela parcela = parcelaRepository.findByIdAndFincaIdAndTenantId(
                        parcelaId, fincaId, tenantId)
                .orElseThrow(() -> new EntityNotFoundException(
                        "Parcela no encontrada: " + parcelaId));

        parcelaRepository.delete(parcela);
    }

    private ParcelaResponse toResponse(Parcela parcela) {
        return ParcelaResponse.builder()
                .id(parcela.getId())
                .tenantId(parcela.getTenantId())
                .fincaId(parcela.getFincaId())
                .nombre(parcela.getNombre())
                .tipoCultivo(parcela.getTipoCultivo())
                .poligono(geoJsonConverter.toGeoJson(parcela.getPoligono()))
                .createdAt(parcela.getCreatedAt())
                .updatedAt(parcela.getUpdatedAt())
                .build();
    }
}