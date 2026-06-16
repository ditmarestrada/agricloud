package es.upv.ditmar.agricloud.aimodel.repository;

import es.upv.ditmar.agricloud.aimodel.model.AiModel;
import es.upv.ditmar.agricloud.aimodel.model.ModelEstado;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AiModelRepository extends JpaRepository<AiModel, String> {

    List<AiModel> findByTenantIdOrderByCreatedAtDesc(String tenantId);

    Optional<AiModel> findByIdAndTenantId(String id, String tenantId);

    Optional<AiModel> findFirstByTenantIdAndEstado(String tenantId, ModelEstado estado);

    boolean existsByTenantIdAndVersion(String tenantId, String version);

    List<AiModel> findByTenantIdAndEstado(String tenantId, ModelEstado estado);
}