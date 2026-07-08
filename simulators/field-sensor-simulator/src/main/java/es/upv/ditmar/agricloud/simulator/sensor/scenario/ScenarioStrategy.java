package es.upv.ditmar.agricloud.simulator.sensor.scenario;

import es.upv.ditmar.agricloud.simulator.sensor.model.TipoSensor;

public interface ScenarioStrategy {
    Double generaLectura(TipoSensor tipo);
}