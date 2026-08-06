package es.upv.ditmar.agricloud.device.service;

import es.upv.ditmar.agricloud.device.config.TenantContext;
import es.upv.ditmar.agricloud.device.dto.*;
import es.upv.ditmar.agricloud.device.model.Dispositivo;
import es.upv.ditmar.agricloud.device.model.EstadoDispositivo;
import es.upv.ditmar.agricloud.device.model.SubtipoDispositivo;
import es.upv.ditmar.agricloud.device.model.TipoDispositivo;
import es.upv.ditmar.agricloud.device.repository.DeviceRepository;
import es.upv.ditmar.agricloud.device.util.EstadoTransicionValidator;
import es.upv.ditmar.agricloud.device.util.GeoJsonConverter;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class DeviceService {

    private final DeviceRepository deviceRepository;
    private final GeoJsonConverter geoJsonConverter;

    private static final Set<SubtipoDispositivo> SUBTIPOS_SENSOR = Set.of(
            SubtipoDispositivo.HUMEDAD_SUELO,
            SubtipoDispositivo.TEMPERATURA,
            SubtipoDispositivo.HUMEDAD_AIRE,
            SubtipoDispositivo.LLUVIA
    );

    private static final Set<SubtipoDispositivo> SUBTIPOS_ACTUADOR = Set.of(
            SubtipoDispositivo.VALVULA,
            SubtipoDispositivo.BOMBA
    );

    public DispositivoResponse create(DispositivoRequest request) {
        String tenantId = TenantContext.getTenantId();

        validarCompatibilidadTipoSubtipo(request.getTipo(), request.getSubtipo());

        if (deviceRepository.existsByNombreAndParcelaIdAndTenantId(
                request.getNombre(), request.getParcelaId(), tenantId)) {
            throw new IllegalArgumentException(
                    "Ya existe un dispositivo con ese nombre en la parcela");
        }

        Dispositivo dispositivo = Dispositivo.builder()
                .tenantId(tenantId)
                .parcelaId(request.getParcelaId())
                .fincaId(request.getFincaId())
                .nombre(request.getNombre())
                .tipo(request.getTipo())
                .subtipo(request.getSubtipo())
                .descripcion(request.getDescripcion())
                .coordenadas(geoJsonConverter.toPoint(request.getCoordenadas()))
                .umbralMinimo(esSensor(request.getTipo()) ? request.getUmbralMinimo() : null)
                .umbralMaximo(esSensor(request.getTipo()) ? request.getUmbralMaximo() : null)
                .build();

        return toResponse(deviceRepository.save(dispositivo));
    }

    public List<DispositivoResponse> findAll(String parcelaId, String fincaId,
                                             String tipo, String estado) {
        String tenantId = TenantContext.getTenantId();

        if (parcelaId != null) {
            return deviceRepository.findAllByParcelaIdAndTenantId(parcelaId, tenantId)
                    .stream().map(this::toResponse).toList();
        }
        if (fincaId != null) {
            return deviceRepository.findAllByFincaIdAndTenantId(fincaId, tenantId)
                    .stream().map(this::toResponse).toList();
        }

        return deviceRepository.findAllByTenantId(tenantId)
                .stream()
                .filter(d -> tipo == null || d.getTipo().name().equals(tipo))
                .filter(d -> estado == null || d.getEstado().name().equals(estado))
                .map(this::toResponse)
                .toList();
    }

    public DispositivoResponse findById(String deviceId) {
        String tenantId = TenantContext.getTenantId();
        return deviceRepository.findByIdAndTenantId(deviceId, tenantId)
                .map(this::toResponse)
                .orElseThrow(() -> new EntityNotFoundException(
                        "Dispositivo no encontrado: " + deviceId));
    }

    public DispositivoResponse update(String deviceId, DispositivoUpdateRequest request) {
        String tenantId = TenantContext.getTenantId();

        Dispositivo dispositivo = deviceRepository.findByIdAndTenantId(deviceId, tenantId)
                .orElseThrow(() -> new EntityNotFoundException(
                        "Dispositivo no encontrado: " + deviceId));

        if (deviceRepository.existsByNombreAndParcelaIdAndTenantIdAndIdNot(
                request.getNombre(), dispositivo.getParcelaId(), tenantId, deviceId)) {
            throw new IllegalArgumentException(
                    "Ya existe un dispositivo con ese nombre en la parcela");
        }

        dispositivo.setNombre(request.getNombre());
        dispositivo.setDescripcion(request.getDescripcion());
        dispositivo.setCoordenadas(geoJsonConverter.toPoint(request.getCoordenadas()));

        if (esSensor(dispositivo.getTipo())) {
            if (request.getUmbralMinimo() == null || request.getUmbralMaximo() == null) {
                throw new IllegalArgumentException(
                        "Los umbrales son obligatorios al editar un dispositivo de tipo sensor");
            }
            if (request.getUmbralMinimo() >= request.getUmbralMaximo()) {
                throw new IllegalArgumentException(
                        "umbralMinimo debe ser menor que umbralMaximo");
            }
            dispositivo.setUmbralMinimo(request.getUmbralMinimo());
            dispositivo.setUmbralMaximo(request.getUmbralMaximo());
        }

        return toResponse(deviceRepository.save(dispositivo));
    }

    public DispositivoResponse cambiarEstado(String deviceId, EstadoRequest request) {
        String tenantId = TenantContext.getTenantId();

        Dispositivo dispositivo = deviceRepository.findByIdAndTenantId(deviceId, tenantId)
                .orElseThrow(() -> new EntityNotFoundException(
                        "Dispositivo no encontrado: " + deviceId));

        if (!EstadoTransicionValidator.esValida(dispositivo.getEstado(), request.getEstado())) {
            throw new IllegalArgumentException(
                    "Transición de estado no válida: " + dispositivo.getEstado()
                            + " → " + request.getEstado());
        }

        dispositivo.setEstado(request.getEstado());
        return toResponse(deviceRepository.save(dispositivo));
    }

    @Transactional
    public DispositivoResponse configurarUmbrales(String deviceId, UmbralRequest request) {
        String tenantId = TenantContext.getTenantId();

        Dispositivo dispositivo = deviceRepository.findByIdAndTenantId(deviceId, tenantId)
                .orElseThrow(() -> new EntityNotFoundException(
                        "Dispositivo no encontrado: " + deviceId));

        if (!esSensor(dispositivo.getTipo())) {
            throw new IllegalArgumentException(
                    "Los umbrales solo aplican a sensores");
        }

        if (request.getUmbralMinimo() != null && request.getUmbralMaximo() != null
                && request.getUmbralMinimo() >= request.getUmbralMaximo()) {
            throw new IllegalArgumentException(
                    "umbralMinimo debe ser menor que umbralMaximo");
        }

        dispositivo.setUmbralMinimo(request.getUmbralMinimo());
        dispositivo.setUmbralMaximo(request.getUmbralMaximo());

        // Auto-transición a CONFIGURADO si estaba en REGISTRADO
        if (dispositivo.getEstado() == EstadoDispositivo.REGISTRADO) {
            dispositivo.setEstado(EstadoDispositivo.CONFIGURADO);
        }

        return toResponse(deviceRepository.save(dispositivo));
    }

    public void delete(String deviceId) {
        String tenantId = TenantContext.getTenantId();

        Dispositivo dispositivo = deviceRepository.findByIdAndTenantId(deviceId, tenantId)
                .orElseThrow(() -> new EntityNotFoundException(
                        "Dispositivo no encontrado: " + deviceId));

        if (dispositivo.getEstado() == EstadoDispositivo.ACTIVO
                || dispositivo.getEstado() == EstadoDispositivo.CONFIGURADO) {
            throw new IllegalArgumentException(
                    "No se puede eliminar un dispositivo en estado "
                            + dispositivo.getEstado());
        }

        deviceRepository.delete(dispositivo);
    }

    public List<DispositivoResponse> findByParcela(String parcelaId) {
        String tenantId = TenantContext.getTenantId();
        return deviceRepository.findAllByParcelaIdAndTenantId(parcelaId, tenantId)
                .stream().map(this::toResponse).toList();
    }

    private boolean esSensor(TipoDispositivo tipo) {
        return tipo == TipoDispositivo.SENSOR;
    }

    private void validarCompatibilidadTipoSubtipo(TipoDispositivo tipo,
                                                  SubtipoDispositivo subtipo) {
        if (tipo == TipoDispositivo.SENSOR && !SUBTIPOS_SENSOR.contains(subtipo)) {
            throw new IllegalArgumentException(
                    "Subtipo " + subtipo + " no es válido para tipo SENSOR");
        }
        if (tipo == TipoDispositivo.ACTUADOR && !SUBTIPOS_ACTUADOR.contains(subtipo)) {
            throw new IllegalArgumentException(
                    "Subtipo " + subtipo + " no es válido para tipo ACTUADOR");
        }
    }

    public DeviceThresholdResponse getUmbrales(String deviceId, String tenantId) {
        Dispositivo dispositivo = deviceRepository.findByIdAndTenantId(deviceId, tenantId)
                .orElseThrow(() -> new EntityNotFoundException(
                        "Dispositivo no encontrado: " + deviceId));

        return DeviceThresholdResponse.builder()
                .deviceId(dispositivo.getId())
                .subtipo(dispositivo.getSubtipo())
                .umbralMinimo(dispositivo.getUmbralMinimo())
                .umbralMaximo(dispositivo.getUmbralMaximo())
                .tieneUmbrales(
                        dispositivo.getUmbralMinimo() != null ||
                                dispositivo.getUmbralMaximo() != null
                )
                .build();
    }

    private DispositivoResponse toResponse(Dispositivo d) {
        return DispositivoResponse.builder()
                .id(d.getId())
                .tenantId(d.getTenantId())
                .parcelaId(d.getParcelaId())
                .fincaId(d.getFincaId())
                .nombre(d.getNombre())
                .tipo(d.getTipo())
                .subtipo(d.getSubtipo())
                .estado(d.getEstado())
                .coordenadas(geoJsonConverter.toGeoJson(d.getCoordenadas()))
                .umbralMinimo(d.getUmbralMinimo())
                .umbralMaximo(d.getUmbralMaximo())
                .descripcion(d.getDescripcion())
                .createdAt(d.getCreatedAt())
                .updatedAt(d.getUpdatedAt())
                .build();
    }
}