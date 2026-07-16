package es.upv.ditmar.agricloud.telemetry.adapter.mqtt;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import es.upv.ditmar.agricloud.telemetry.application.command.Command;
import es.upv.ditmar.agricloud.telemetry.application.command.ingest.IngestAlertEdgeCommand;
import es.upv.ditmar.agricloud.telemetry.application.command.ingest.IngestDailyCommand;
import es.upv.ditmar.agricloud.telemetry.application.command.ingest.IngestHourlyCommand;
import es.upv.ditmar.agricloud.telemetry.domain.model.TipoSensor;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.Instant;

@Slf4j
@Component
@RequiredArgsConstructor
public class MqttPayloadParser {

    private final ObjectMapper objectMapper;

    public Command<?> parse(String topic, String payload) {
        try {
            JsonNode json = objectMapper.readTree(payload);
            String tenantId = extractTenantId(topic);

            if (topic.contains("/alerts/")) {
                return parseAlert(tenantId, json);
            } else if (topic.contains("/aggregates/")) {
                return parseHourly(tenantId, json);
            } else if (topic.contains("/summary/")) {
                return parseDaily(tenantId, json);
            } else {
                throw new IllegalArgumentException("Tópico MQTT no reconocido: " + topic);
            }

        } catch (Exception e) {
            log.error("Error parseando mensaje MQTT. Topic: {} Payload: {}", topic, payload, e);
            throw new IllegalArgumentException("Payload MQTT inválido: " + e.getMessage(), e);
        }
    }

    private IngestAlertEdgeCommand parseAlert(String tenantId, JsonNode json) {
        return new IngestAlertEdgeCommand(
                json.get("id").asText(),
                tenantId,
                json.get("fincaId").asText(),
                json.get("parcelaId").asText(),
                json.get("deviceId").asText(),
                TipoSensor.valueOf(json.get("tipoSensor").asText()),
                json.get("valor").asDouble(),
                json.get("unidad").asText(),
                json.get("tipoAlerta").asText(),
                json.get("severidad").asText(),
                json.get("confianza").asDouble(),
                json.get("accionTomada").asText(),
                json.has("duracionMinutos") && !json.get("duracionMinutos").isNull()
                        ? json.get("duracionMinutos").asInt()
                        : null,
                json.get("decision").asText(),
                Instant.parse(json.get("occurredAt").asText())
        );
    }

    private IngestHourlyCommand parseHourly(String tenantId, JsonNode json) {
        return new IngestHourlyCommand(
                tenantId,
                json.get("fincaId").asText(),
                json.get("parcelaId").asText(),
                json.get("tipoSensor").asText(),
                Instant.parse(json.get("periodStart").asText()),
                json.get("valorMedio").asDouble(),
                json.get("valorMinimo").asDouble(),
                json.get("valorMaximo").asDouble(),
                json.get("numLecturas").asInt(),
                json.get("unidad").asText()
        );
    }

    private IngestDailyCommand parseDaily(String tenantId, JsonNode json) {
        return new IngestDailyCommand(
                tenantId,
                json.get("fincaId").asText(),
                json.get("parcelaId").asText(),
                Instant.parse(json.get("dayStart").asText()),
                json.has("humedadMedia") ? json.get("humedadMedia").asDouble() : null,
                json.has("temperaturaMedia") ? json.get("temperaturaMedia").asDouble() : null,
                json.has("lecturasRecibidas") ? json.get("lecturasRecibidas").asInt() : 0,
                json.has("alertasCriticas") ? json.get("alertasCriticas").asInt() : 0,
                json.has("riegosNormales") ? json.get("riegosNormales").asInt() : 0,
                json.has("riegosUrgentes") ? json.get("riegosUrgentes").asInt() : 0
        );
    }

    private String extractTenantId(String topic) {
        // edge/{tenantId}/alerts/critical
        // edge/{tenantId}/aggregates/hourly
        // edge/{tenantId}/summary/daily
        String[] parts = topic.split("/");
        return parts[1];
    }
}