package es.upv.ditmar.agricloud.farm.repository;

import es.upv.ditmar.agricloud.farm.model.Parcela;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ParcelaRepository extends JpaRepository<Parcela, String> {

    List<Parcela> findAllByFincaIdAndTenantId(String fincaId, String tenantId);

    Optional<Parcela> findByIdAndFincaIdAndTenantId(String id, String fincaId, String tenantId);

    boolean existsByNombreAndFincaId(String nombre, String fincaId);

    boolean existsByNombreAndFincaIdAndIdNot(String nombre, String fincaId, String id);

    void deleteAllByFincaIdAndTenantId(String fincaId, String tenantId);
}