package es.upv.ditmar.agricloud.simulator.sensor.scenario;

import es.upv.ditmar.agricloud.simulator.sensor.model.SensorState;
import es.upv.ditmar.agricloud.simulator.sensor.model.TipoSensor;
import org.springframework.stereotype.Component;

@Component("HEAVY_RAIN")
public class HeavyRainScenario implements ScenarioStrategy {

    private final SensorState state = new SensorState();

    @Override
    public Double generaLectura(TipoSensor tipo) {
        return switch (tipo) {
            case HUMEDAD_SUELO -> {
                state.setHumedadSuelo(
                        Math.min(95.0, state.getHumedadSuelo() + (1.0 + Math.random() * 2)));
                yield state.getHumedadSuelo() + (Math.random() * 2 - 1);
            }
            case TEMPERATURA -> 14.0 + Math.random() * 6;   // 14-20°C
            case HUMEDAD_AIRE -> 85.0 + Math.random() * 13; // 85-98%
            case LLUVIA -> 20.0 + Math.random() * 60;       // 20-80mm
        };
    }
}