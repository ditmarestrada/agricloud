package es.upv.ditmar.agricloud.farm.repository;

import es.upv.ditmar.agricloud.farm.model.Finca;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface FincaRepository extends JpaRepository<Finca, String> {

    List<Finca> findAllByTenantId(String tenantId);

    Optional<Finca> findByIdAndTenantId(String id, String tenantId);

    boolean existsByNombreAndTenantId(String nombre, String tenantId);

    boolean existsByNombreAndTenantIdAndIdNot(String nombre, String tenantId, String id);

    void deleteAllByTenantId(String tenantId);
}