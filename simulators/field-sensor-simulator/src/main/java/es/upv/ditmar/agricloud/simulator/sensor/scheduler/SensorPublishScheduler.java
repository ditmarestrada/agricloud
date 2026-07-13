package es.upv.ditmar.agricloud.simulator.sensor.scheduler;

import es.upv.ditmar.agricloud.simulator.sensor.config.SimulatorProperties;
import es.upv.ditmar.agricloud.simulator.sensor.model.SensorReading;
import es.upv.ditmar.agricloud.simulator.sensor.model.TipoSensor;
import es.upv.ditmar.agricloud.simulator.sensor.mqtt.SensorMqttPublisher;
import es.upv.ditmar.agricloud.simulator.sensor.scenario.ScenarioStrategy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Map;

@Slf4j
@Component
@RequiredArgsConstructor
public class SensorPublishScheduler {

    private final SensorMqttPublisher publisher;
    private final Map<String, ScenarioStrategy> scenarios;
    private final SimulatorProperties simulatorProperties;

    @Scheduled(fixedDelayString = "${simulator.publish-interval-seconds:30}000")
    public void publish() {
        String activeScenario = simulatorProperties.getActiveScenario();
        ScenarioStrategy scenario = scenarios.get(activeScenario);

        if (scenario == null) {
            log.error("Escenario no reconocido: {} — usando NORMAL", activeScenario);
            scenario = scenarios.get("NORMAL");
        }

        Map<String, String> deviceIds = simulatorProperties.getDeviceIds();
        int publicados = 0;

        for (TipoSensor tipo : TipoSensor.values()) {
            String deviceId = deviceIds.get(tipo.name());

            if (deviceId == null || deviceId.isBlank()) {
                log.warn("Sin deviceId configurado para tipo={} (nodo={}) — se omite esta lectura",
                        tipo, simulatorProperties.getNodeId());
                continue;
            }

            Double valor = scenario.generaLectura(tipo);

            SensorReading reading = SensorReading.builder()
                    .valor(valor)
                    .unidad(tipo.getUnidad())
                    .occurredAt(Instant.now())
                    .build();

            String topic = String.format("field/%s/%s/%s/sensor/%s/%s",
                    simulatorProperties.getTenantId(),
                    simulatorProperties.getFincaId(),
                    simulatorProperties.getParcelaId(),
                    deviceId,
                    tipo.getMqttSuffix());

            publisher.publish(topic, reading);
            publicados++;
        }

        log.info("Publicadas {} lecturas — escenario={} nodo={}",
                publicados, activeScenario, simulatorProperties.getNodeId());
    }
}