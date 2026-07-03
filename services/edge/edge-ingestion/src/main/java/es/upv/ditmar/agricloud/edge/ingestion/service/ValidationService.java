package es.upv.ditmar.agricloud.edge.ingestion.service;

import es.upv.ditmar.agricloud.edge.ingestion.model.TipoSensor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class ValidationService {

    private static final double HUMEDAD_MIN = 0.0;
    private static final double HUMEDAD_MAX = 100.0;
    private static final double TEMPERATURA_MIN = -20.0;
    private static final double TEMPERATURA_MAX = 60.0;
    private static final double LLUVIA_MIN = 0.0;
    private static final double LLUVIA_MAX = 500.0;

    public boolean isValid(TipoSensor tipoSensor, Double valor) {
        if (valor == null) {
            log.warn("Valor nulo para tipoSensor={}", tipoSensor);
            return false;
        }

        boolean valid = switch (tipoSensor) {
            case HUMEDAD_SUELO, HUMEDAD_AIRE ->
                    valor >= HUMEDAD_MIN && valor <= HUMEDAD_MAX;
            case TEMPERATURA ->
                    valor >= TEMPERATURA_MIN && valor <= TEMPERATURA_MAX;
            case LLUVIA ->
                    valor >= LLUVIA_MIN && valor <= LLUVIA_MAX;
        };

        if (!valid) {
            log.warn("Valor fuera de rango: tipoSensor={} valor={}", tipoSensor, valor);
        }

        return valid;
    }
}