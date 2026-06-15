package es.upv.ditmar.agricloud.device.util;

import es.upv.ditmar.agricloud.device.model.EstadoDispositivo;

import java.util.Map;
import java.util.Set;

public class EstadoTransicionValidator {

    private static final Map<EstadoDispositivo, Set<EstadoDispositivo>> TRANSICIONES_VALIDAS =
            Map.of(
                    EstadoDispositivo.REGISTRADO,  Set.of(EstadoDispositivo.CONFIGURADO),
                    EstadoDispositivo.CONFIGURADO, Set.of(EstadoDispositivo.ACTIVO, EstadoDispositivo.INACTIVO),
                    EstadoDispositivo.ACTIVO,      Set.of(EstadoDispositivo.INACTIVO, EstadoDispositivo.FALLO),
                    EstadoDispositivo.INACTIVO,    Set.of(EstadoDispositivo.ACTIVO, EstadoDispositivo.REGISTRADO),
                    EstadoDispositivo.FALLO,       Set.of(EstadoDispositivo.REGISTRADO, EstadoDispositivo.INACTIVO)
            );

    public static boolean esValida(EstadoDispositivo actual, EstadoDispositivo nuevo) {
        return TRANSICIONES_VALIDAS.getOrDefault(actual, Set.of()).contains(nuevo);
    }

    private EstadoTransicionValidator() {
        // clase utilitaria — no instanciar
    }
}