package es.upv.ditmar.agricloud.simulator.sensor.scenario;

import es.upv.ditmar.agricloud.simulator.sensor.model.SensorState;
import es.upv.ditmar.agricloud.simulator.sensor.model.TipoSensor;
import org.springframework.stereotype.Component;

@Component("FROST")
public class FrostScenario implements ScenarioStrategy {

    private final SensorState state = new SensorState();

    @Override
    public Double generaLectura(TipoSensor tipo) {
        return switch (tipo) {
            case HUMEDAD_SUELO -> 30.0 + Math.random() * 20; // 30-50%
            case TEMPERATURA -> {
                state.setTemperatura(
                        Math.max(-5.0, state.getTemperatura() - (0.3 + Math.random() * 0.5)));
                yield state.getTemperatura() + (Math.random() * 0.5 - 0.25);
            }
            case HUMEDAD_AIRE -> 60.0 + Math.random() * 20; // 60-80%
            case LLUVIA -> 0.0;
        };
    }
}