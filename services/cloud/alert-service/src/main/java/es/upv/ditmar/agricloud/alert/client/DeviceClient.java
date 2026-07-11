package es.upv.ditmar.agricloud.alert.client;

import lombok.extern.slf4j.Slf4j;
import es.upv.ditmar.agricloud.alert.dto.DeviceThresholdDto;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;

import java.util.Optional;

@Slf4j
@Component
public class DeviceClient {

    private final WebClient webClient;

    public DeviceClient(
         WebClient apiDeviceClient
    ) {
        this.webClient = apiDeviceClient;
    }

    /**
     * Consulta los umbrales de un dispositivo en el Device Service.
     * Devuelve vacío si el dispositivo no existe o no tiene umbrales.
     */
    public Optional<DeviceThresholdDto> getUmbrales(String deviceId, String tenantId) {
        try {
            DeviceThresholdDto response = webClient.get()
                    .uri("/api/devices/{deviceId}/thresholds?tenantId={tenantId}",
                            deviceId, tenantId)
                    .retrieve()
                    .bodyToMono(DeviceThresholdDto.class)
                    .block();

            if (response == null || !Boolean.TRUE.equals(response.getTieneUmbrales())) {
                log.debug("Sin umbrales configurados para deviceId={}", deviceId);
                return Optional.empty();
            }

            return Optional.of(response);

        } catch (Exception e) {
            log.warn("Error consultando umbrales de deviceId={}: {}", deviceId, e.getMessage());
            return Optional.empty();
        }
    }
    
}
