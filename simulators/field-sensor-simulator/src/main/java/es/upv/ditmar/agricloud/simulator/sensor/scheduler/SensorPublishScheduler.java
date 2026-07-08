package es.upv.ditmar.agricloud.simulator.sensor.scheduler;

import es.upv.ditmar.agricloud.simulator.sensor.model.SensorReading;
import es.upv.ditmar.agricloud.simulator.sensor.model.TipoSensor;
import es.upv.ditmar.agricloud.simulator.sensor.mqtt.SensorMqttPublisher;
import es.upv.ditmar.agricloud.simulator.sensor.scenario.ScenarioStrategy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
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

    @Value("${simulator.tenant-id}")
    private String tenantId;

    @Value("${simulator.finca-id}")
    private String fincaId;

    @Value("${simulator.parcela-id}")
    private String parcelaId;

    @Value("${simulator.device-id}")
    private String deviceId;

    @Value("${simulator.active-scenario}")
    private String activeScenario;

    @Scheduled(fixedDelayString = "${simulator.publish-interval-seconds:30}000")
    public void publish() {
        ScenarioStrategy scenario = scenarios.get(activeScenario);

        if (scenario == null) {
            log.error("Escenario no reconocido: {} — usando NORMAL", activeScenario);
            scenario = scenarios.get("NORMAL");
        }

        for (TipoSensor tipo : TipoSensor.values()) {
            Double valor = scenario.generaLectura(tipo);

            SensorReading reading = SensorReading.builder()
                    .valor(valor)
                    .unidad(tipo.getUnidad())
                    .occurredAt(Instant.now())
                    .build();

            String topic = String.format("field/%s/%s/%s/sensor/%s/%s",
                    tenantId, fincaId, parcelaId, deviceId, tipo.getMqttSuffix());

            publisher.publish(topic, reading);
        }

        log.info("Publicadas {} lecturas — escenario={} device={}",
                TipoSensor.values().length, activeScenario, deviceId);
    }
}