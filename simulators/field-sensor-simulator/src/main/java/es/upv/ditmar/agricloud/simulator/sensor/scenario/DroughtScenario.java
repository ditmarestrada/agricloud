package es.upv.ditmar.agricloud.simulator.sensor.scenario;

import es.upv.ditmar.agricloud.simulator.sensor.model.SensorState;
import es.upv.ditmar.agricloud.simulator.sensor.model.TipoSensor;
import org.springframework.stereotype.Component;

@Component("DROUGHT")
public class DroughtScenario implements ScenarioStrategy {

    private final SensorState state = new SensorState();

    @Override
    public Double generaLectura(TipoSensor tipo) {
        return switch (tipo) {
            case HUMEDAD_SUELO -> {
                state.setHumedadSuelo(
                        Math.max(10.0, state.getHumedadSuelo() - (0.5 + Math.random())));
                yield state.getHumedadSuelo() + (Math.random() * 2 - 1);
            }
            case TEMPERATURA -> 28.0 + Math.random() * 10;  // 28-38°C
            case HUMEDAD_AIRE -> 20.0 + Math.random() * 15; // 20-35%
            case LLUVIA -> 0.0;
        };
    }
}