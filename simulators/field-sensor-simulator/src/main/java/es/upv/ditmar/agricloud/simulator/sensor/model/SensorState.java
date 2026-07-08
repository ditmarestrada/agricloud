package es.upv.ditmar.agricloud.simulator.sensor.model;

import lombok.Data;

@Data
public class SensorState {
    private double humedadSuelo = 50.0;
    private double temperatura  = 22.0;
    private double humedadAire  = 50.0;
    private double lluvia       = 0.0;
}