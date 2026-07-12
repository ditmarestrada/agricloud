package es.upv.ditmar.agricloud.alert.client;

import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestTemplate;

@Slf4j
@Component
@RequiredArgsConstructor
public class DeviceServiceClient {

    private final RestTemplate restTemplate;

    @Value("${services.device.url}")
    private String deviceServiceUrl;

    public DeviceInfo obtenerDispositivo(String tenantId, String deviceId) {
        String url = deviceServiceUrl + "/api/devices/" + deviceId;

        HttpHeaders headers = new HttpHeaders();
        headers.set("X-Tenant-ID", tenantId);

        try {
            return restTemplate.exchange(
                    url, HttpMethod.GET, new HttpEntity<>(headers), DeviceInfo.class
            ).getBody();
        } catch (HttpClientErrorException.NotFound ex) {
            throw new EntityNotFoundException("Dispositivo no encontrado: " + deviceId);
        } catch (HttpClientErrorException ex) {
            log.warn("device-service respondió {} al consultar device={}", ex.getStatusCode(), deviceId);
            throw new DeviceServiceUnavailableException(
                    "Error al validar el dispositivo contra device-service", ex);
        } catch (ResourceAccessException ex) {
            log.warn("device-service no disponible al consultar device={}: {}", deviceId, ex.getMessage());
            throw new DeviceServiceUnavailableException(
                    "device-service no disponible", ex);
        }
    }
}