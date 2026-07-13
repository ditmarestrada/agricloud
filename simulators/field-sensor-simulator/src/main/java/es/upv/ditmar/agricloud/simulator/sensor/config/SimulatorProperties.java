package es.upv.ditmar.agricloud.simulator.sensor.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import java.util.Map;

@Data
@Configuration
@ConfigurationProperties(prefix = "simulator")
public class SimulatorProperties {

    private String tenantId;
    private String fincaId;
    private String parcelaId;
    private String nodeId;
    private String activeScenario;
    private int publishIntervalSeconds;

    /**
     * deviceId real (ULID de device-service) por cada TipoSensor.
     * Ej: HUMEDAD_SUELO -> "01J...", TEMPERATURA -> "01K..."
     */
    private Map<String, String> deviceIds;
}