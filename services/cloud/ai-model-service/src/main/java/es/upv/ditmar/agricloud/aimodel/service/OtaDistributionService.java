package es.upv.ditmar.agricloud.aimodel.service;

import es.upv.ditmar.agricloud.aimodel.mqtt.OtaMqttPublisher;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class OtaDistributionService {

    private final OtaMqttPublisher otaMqttPublisher;

    public boolean notify(String tenantId, String modelId, String version, String checksum) {
        log.info("Distribuyendo modelo OTA. Tenant: {} Version: {}", tenantId, version);
        return otaMqttPublisher.publish(tenantId, modelId, version, checksum);
    }
}