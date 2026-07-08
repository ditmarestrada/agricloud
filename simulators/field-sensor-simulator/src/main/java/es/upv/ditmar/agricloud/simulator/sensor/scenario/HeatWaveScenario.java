package es.upv.ditmar.agricloud.simulator.sensor.scenario;

import es.upv.ditmar.agricloud.simulator.sensor.model.SensorState;
import es.upv.ditmar.agricloud.simulator.sensor.model.TipoSensor;
import org.springframework.stereotype.Component;

@Component("HEAT_WAVE")
public class HeatWaveScenario implements ScenarioStrategy {

    private final SensorState state = new SensorState();

    @Override
    public Double generaLectura(TipoSensor tipo) {
        return switch (tipo) {
            case HUMEDAD_SUELO -> {
                state.setHumedadSuelo(
                        Math.max(15.0, state.getHumedadSuelo() - (1.0 + Math.random() * 2)));
                yield state.getHumedadSuelo() + (Math.random() * 2 - 1);
            }
            case TEMPERATURA -> 38.0 + Math.random() * 7;   // 38-45°C
            case HUMEDAD_AIRE -> 15.0 + Math.random() * 10; // 15-25%
            case LLUVIA -> 0.0;
        };
    }
}