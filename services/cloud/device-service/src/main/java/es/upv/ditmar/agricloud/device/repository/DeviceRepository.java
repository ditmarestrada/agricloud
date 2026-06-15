package es.upv.ditmar.agricloud.device.repository;

import es.upv.ditmar.agricloud.device.model.Dispositivo;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface DeviceRepository extends JpaRepository<Dispositivo, String>,
        JpaSpecificationExecutor<Dispositivo> {

    Optional<Dispositivo> findByIdAndTenantId(String id, String tenantId);

    List<Dispositivo> findAllByTenantId(String tenantId);

    List<Dispositivo> findAllByParcelaIdAndTenantId(String parcelaId, String tenantId);

    List<Dispositivo> findAllByFincaIdAndTenantId(String fincaId, String tenantId);

    boolean existsByNombreAndParcelaIdAndTenantId(String nombre, String parcelaId, String tenantId);

    boolean existsByNombreAndParcelaIdAndTenantIdAndIdNot(String nombre, String parcelaId,
                                                          String tenantId, String id);
}