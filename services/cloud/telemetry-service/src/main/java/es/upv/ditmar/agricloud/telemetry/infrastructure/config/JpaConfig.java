package es.upv.ditmar.agricloud.telemetry.infrastructure.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.transaction.annotation.EnableTransactionManagement;

@Configuration
@EnableTransactionManagement
@EnableJpaRepositories(basePackages = "es.upv.ditmar.agricloud.telemetry.infrastructure.persistence")
public class JpaConfig {
}
