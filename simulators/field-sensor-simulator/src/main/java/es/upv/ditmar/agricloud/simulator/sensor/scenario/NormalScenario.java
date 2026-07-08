package es.upv.ditmar.agricloud.simulator.sensor.scenario;

import es.upv.ditmar.agricloud.simulator.sensor.model.SensorState;
import es.upv.ditmar.agricloud.simulator.sensor.model.TipoSensor;
import org.springframework.stereotype.Component;

@Component("NORMAL")
public class NormalScenario implements ScenarioStrategy {

    private final SensorState state = new SensorState();

    @Override
    public Double generaLectura(TipoSensor tipo) {
        return switch (tipo) {
            case HUMEDAD_SUELO -> 45.0 + Math.random() * 20; // 45-65%
            case TEMPERATURA   -> 18.0 + Math.random() * 10; // 18-28°C
            case HUMEDAD_AIRE  -> 40.0 + Math.random() * 20; // 40-60%
            case LLUVIA        -> 0.0;
        };
    }
}