package es.upv.ditmar.agricloud.telemetry.adapter.mqtt;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import es.upv.ditmar.agricloud.telemetry.application.command.ingest.IngestLecturaCommand;
import es.upv.ditmar.agricloud.telemetry.domain.model.TipoAgregado;
import es.upv.ditmar.agricloud.telemetry.domain.model.TipoLectura;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.Instant;

/**
 * Parsea el tópico MQTT y el payload JSON para construir un IngestLecturaCommand.
 *
 * Tópicos esperados:
 *   /edge/{tenantId}/alerts/critical
 *   /edge/{tenantId}/aggregates/hourly
 *   /edge/{tenantId}/summary/daily
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class MqttPayloadParser {

    private final ObjectMapper objectMapper;

    public IngestLecturaCommand parse(String topic, String payload) {
        try {
            String[] parts = topic.split("/");
            String tenantId = parts[2]; // /edge/{tenantId}/...
            TipoAgregado agregado = resolveAgregado(topic);

            JsonNode json = objectMapper.readTree(payload);

            return new IngestLecturaCommand(
                    tenantId,
                    json.get("deviceId").asText(),
                    json.get("parcelaId").asText(),
                    json.get("fincaId").asText(),
                    TipoLectura.valueOf(json.get("tipo").asText()),
                    agregado,
                    json.get("valor").asDouble(),
                    json.has("unidad") ? json.get("unidad").asText() : "",
                    Instant.parse(json.get("timestamp").asText())
            );
        } catch (Exception e) {
            log.error("Error parseando mensaje MQTT. Topic: {} Payload: {}", topic, payload, e);
            throw new IllegalArgumentException("Payload MQTT inválido: " + e.getMessage(), e);
        }
    }

    private TipoAgregado resolveAgregado(String topic) {
        if (topic.contains("/alerts/"))     return TipoAgregado.ALERT;
        if (topic.contains("/aggregates/")) return TipoAgregado.HOURLY;
        if (topic.contains("/summary/"))    return TipoAgregado.DAILY;
        throw new IllegalArgumentException("Tópico MQTT no reconocido: " + topic);
    }
}
