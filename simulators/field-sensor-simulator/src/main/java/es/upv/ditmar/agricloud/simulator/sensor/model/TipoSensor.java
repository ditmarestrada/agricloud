package es.upv.ditmar.agricloud.simulator.sensor.model;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum TipoSensor {
    HUMEDAD_SUELO("%",  "soil_moisture"),
    TEMPERATURA("°C",  "temperature"),
    HUMEDAD_AIRE("%",   "humidity_air"),
    LLUVIA("mm",        "rainfall");

    private final String unidad;
    private final String mqttSuffix;
}