package es.upv.ditmar.agricloud.alert.service;

import es.upv.ditmar.agricloud.alert.client.DeviceClient;
import es.upv.ditmar.agricloud.alert.dto.DeviceThresholdDto;
import es.upv.ditmar.agricloud.alert.model.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Slf4j
@Component
@RequiredArgsConstructor
public class ThresholdEvaluator {

    private static final double PORCENTAJE_WARNING  = 0.10;
    private static final double PORCENTAJE_CRITICAL = 0.25;

    private final DeviceClient deviceClient;

    /**
     * Evalúa si el valor medido supera algún umbral del dispositivo.
     * Consulta los umbrales directamente en Device Service via HTTP.
     * Devuelve resultado si hay violación, vacío si no hay umbral o no se supera.
     */
    public Optional<EvaluationResult> evaluate(String tenantId, String deviceId,
                                               TipoSensor tipoSensor, Double valor,
                                               String unidad) {

        Optional<DeviceThresholdDto> umbralOpt = deviceClient.getUmbrales(deviceId, tenantId);

        if (umbralOpt.isEmpty()) {
            log.debug("Sin umbrales para deviceId={} — alerta omitida", deviceId);
            return Optional.empty();
        }

        DeviceThresholdDto umbral = umbralOpt.get();

        // Violación por debajo del mínimo
        if (umbral.getUmbralMinimo() != null && valor < umbral.getUmbralMinimo()) {
            double desviacion = (umbral.getUmbralMinimo() - valor) / umbral.getUmbralMinimo();
            Severidad severidad = calcularSeveridad(desviacion);
            AlertType tipo = resolverTipoMin(tipoSensor);
            String mensaje = String.format(
                    "Valor %.2f %s por debajo del mínimo %.2f %s para %s",
                    valor, unidad, umbral.getUmbralMinimo(), unidad, tipoSensor);
            return Optional.of(new EvaluationResult(tipo, severidad, mensaje, umbral.getUmbralMinimo()));
        }

        // Violación por encima del máximo
        if (umbral.getUmbralMaximo() != null && valor > umbral.getUmbralMaximo()) {
            double desviacion = (valor - umbral.getUmbralMaximo()) / umbral.getUmbralMaximo();
            Severidad severidad = calcularSeveridad(desviacion);
            AlertType tipo = resolverTipoMax(tipoSensor);
            String mensaje = String.format(
                    "Valor %.2f %s por encima del máximo %.2f %s para %s",
                    valor, unidad, umbral.getUmbralMaximo(), unidad, tipoSensor);
            return Optional.of(new EvaluationResult(tipo, severidad, mensaje, umbral.getUmbralMaximo()));
        }

        log.debug("Valor={} dentro de rango [{}, {}] para deviceId={}",
                valor, umbral.getUmbralMinimo(), umbral.getUmbralMaximo(), deviceId);
        return Optional.empty();
    }

    private Severidad calcularSeveridad(double desviacion) {
        if (desviacion > PORCENTAJE_CRITICAL) return Severidad.CRITICAL;
        if (desviacion > PORCENTAJE_WARNING)  return Severidad.WARNING;
        return Severidad.INFO;
    }

    private AlertType resolverTipoMin(TipoSensor tipoSensor) {
        return switch (tipoSensor) {
            case HUMEDAD_SUELO, HUMEDAD_AIRE -> AlertType.HUMEDAD_BAJA;
            case TEMPERATURA                 -> AlertType.TEMPERATURA_BAJA;
            case LLUVIA                      -> AlertType.HUMEDAD_BAJA;
        };
    }

    private AlertType resolverTipoMax(TipoSensor tipoSensor) {
        return switch (tipoSensor) {
            case HUMEDAD_SUELO, HUMEDAD_AIRE -> AlertType.HUMEDAD_ALTA;
            case TEMPERATURA                 -> AlertType.TEMPERATURA_ALTA;
            case LLUVIA                      -> AlertType.LLUVIA_INTENSA;
        };
    }

    /**
     * Resultado de la evaluación de umbrales.
     */
    public record EvaluationResult(
            AlertType tipo,
            Severidad severidad,
            String mensaje,
            Double umbralSuperado
    ) {}
}