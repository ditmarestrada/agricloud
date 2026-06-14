package es.upv.ditmar.agricloud.telemetry.domain.model;

public enum TipoAgregado {
    ALERT,   // lectura crítica inmediata del edge
    HOURLY,  // agregado horario del edge
    DAILY    // resumen diario del edge
}
