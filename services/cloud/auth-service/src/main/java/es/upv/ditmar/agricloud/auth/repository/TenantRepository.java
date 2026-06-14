package es.upv.ditmar.agricloud.auth.repository;

import es.upv.ditmar.agricloud.auth.model.Tenant;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface TenantRepository extends JpaRepository<Tenant, String> {
}