package es.upv.ditmar.agricloud.alert.repository;

import es.upv.ditmar.agricloud.alert.model.AlertThreshold;
import es.upv.ditmar.agricloud.alert.model.TipoSensor;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AlertThresholdRepository extends JpaRepository<AlertThreshold, String> {

    List<AlertThreshold> findByTenantIdAndActivoTrue(String tenantId);

    Optional<AlertThreshold> findByTenantIdAndDeviceIdAndTipoSensor(
            String tenantId,
            String deviceId,
            TipoSensor tipoSensor
    );

    Optional<AlertThreshold> findByIdAndTenantId(String id, String tenantId);

    List<AlertThreshold> findByTenantIdAndDeviceIdAndActivoTrue(
            String tenantId,
            String deviceId
    );
}