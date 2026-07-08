package es.upv.ditmar.agricloud.edge.ai.accumulator;

import lombok.Getter;

@Getter
public class SensorAccumulator {

    private double suma = 0.0;
    private double min = Double.MAX_VALUE;
    private double max = Double.MIN_VALUE;
    private int count = 0;
    private String unidad;

    public synchronized void add(double valor, String unidad) {
        this.unidad = unidad;
        suma += valor;
        if (valor < min) min = valor;
        if (valor > max) max = valor;
        count++;
    }

    public synchronized double getMedia() {
        return count == 0 ? 0.0 : suma / count;
    }

    public synchronized void reset() {
        suma = 0.0;
        min = Double.MAX_VALUE;
        max = Double.MIN_VALUE;
        count = 0;
        unidad= "";
    }

    public synchronized boolean hasData() {
        return count > 0;
    }
}