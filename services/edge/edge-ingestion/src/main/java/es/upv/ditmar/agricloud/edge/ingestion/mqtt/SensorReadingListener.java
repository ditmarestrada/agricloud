package es.upv.ditmar.agricloud.edge.ingestion.mqtt;

import com.fasterxml.jackson.databind.ObjectMapper;
import es.upv.ditmar.agricloud.edge.ingestion.dto.SensorReadingDto;
import es.upv.ditmar.agricloud.edge.ingestion.model.TipoSensor;
import es.upv.ditmar.agricloud.edge.ingestion.service.IngestionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.integration.annotation.ServiceActivator;
import org.springframework.messaging.Message;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class SensorReadingListener {

    private final IngestionService ingestionService;
    private final ObjectMapper objectMapper;

    @ServiceActivator(inputChannel = "mqttInputChannel")
    public void onMessage(Message<String> message) {
        String topic = (String) message.getHeaders()
                .get("mqtt_receivedTopic");
        String payload = message.getPayload();

        log.debug("Mensaje recibido tópico={}", topic);

        try {
            // Parsear tópico: field/{tenantId}/{fincaId}/{parcelaId}/sensor/{deviceId}/{tipoSensor}
            String[] parts = topic.split("/");
            if (parts.length != 7) {
                log.warn("Tópico inválido — esperados 7 segmentos: {}", topic);
                return;
            }

            String tenantId  = parts[1];
            String fincaId   = parts[2];
            String parcelaId = parts[3];
            // parts[4] = "sensor"
            String deviceId  = parts[5];
            String tipoRaw   = parts[6];

            TipoSensor tipoSensor = mapTipoSensor(tipoRaw);
            if (tipoSensor == null) {
                log.warn("TipoSensor no reconocido: {}", tipoRaw);
                return;
            }

            SensorReadingDto dto = objectMapper.readValue(payload, SensorReadingDto.class);
            ingestionService.ingest(tenantId, fincaId, parcelaId, deviceId, tipoSensor, dto);

        } catch (Exception e) {
            log.error("Error procesando mensaje MQTT tópico={}: {}", topic, e.getMessage());
        }
    }

    private TipoSensor mapTipoSensor(String raw) {
        return switch (raw) {
            case "soil_moisture" -> TipoSensor.HUMEDAD_SUELO;
            case "temperature"   -> TipoSensor.TEMPERATURA;
            case "humidity_air"  -> TipoSensor.HUMEDAD_AIRE;
            case "rainfall"      -> TipoSensor.LLUVIA;
            default              -> null;
        };
    }
}