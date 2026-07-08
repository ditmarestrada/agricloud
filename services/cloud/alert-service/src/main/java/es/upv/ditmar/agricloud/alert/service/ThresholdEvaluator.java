package es.upv.ditmar.agricloud.alert.service;

import es.upv.ditmar.agricloud.alert.model.*;
import es.upv.ditmar.agricloud.alert.repository.AlertThresholdRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Slf4j
@Component
@RequiredArgsConstructor
public class ThresholdEvaluator {

    private static final double UMBRAL_WARNING = 0.10;
    private static final double UMBRAL_CRITICAL = 0.25;

    private final AlertThresholdRepository thresholdRepository;

    /**
     * Evalúa si el valor medido supera algún umbral configurado para el device.
     * Devuelve un EvaluationResult si hay violación, vacío si no hay umbral o no se supera.
     */
    public Optional<EvaluationResult> evaluate(String tenantId, String deviceId,
                                               TipoSensor tipoSensor, Double valor, String unidad) {

        Optional<AlertThreshold> thresholdOpt = thresholdRepository
                .findByTenantIdAndDeviceIdAndTipoSensor(tenantId, deviceId, tipoSensor);

        if (thresholdOpt.isEmpty()) {
            log.debug("Sin umbral configurado para device={} tipoSensor={}", deviceId, tipoSensor);
            return Optional.empty();
        }

        AlertThreshold threshold = thresholdOpt.get();

        if (!threshold.getActivo()) {
            return Optional.empty();
        }

        // Violación por debajo del mínimo
        if (threshold.getValorMinimo() != null && valor < threshold.getValorMinimo()) {
            double desviacion = (threshold.getValorMinimo() - valor) / threshold.getValorMinimo();
            Severidad severidad = calcularSeveridad(desviacion);
            AlertType tipo = resolverTipoMin(tipoSensor);
            String mensaje = String.format(
                    "Valor %.2f %s por debajo del mínimo %.2f %s para %s",
                    valor, unidad, threshold.getValorMinimo(), unidad, tipoSensor);
            return Optional.of(new EvaluationResult(tipo, severidad, mensaje, threshold.getValorMinimo()));
        }

        // Violación por encima del máximo
        if (threshold.getValorMaximo() != null && valor > threshold.getValorMaximo()) {
            double desviacion = (valor - threshold.getValorMaximo()) / threshold.getValorMaximo();
            Severidad severidad = calcularSeveridad(desviacion);
            AlertType tipo = resolverTipoMax(tipoSensor);
            String mensaje = String.format(
                    "Valor %.2f %s por encima del máximo %.2f %s para %s",
                    valor, unidad, threshold.getValorMaximo(), unidad, tipoSensor);
            return Optional.of(new EvaluationResult(tipo, severidad, mensaje, threshold.getValorMaximo()));
        }

        return Optional.empty();
    }

    private Severidad calcularSeveridad(double desviacion) {
        if (desviacion > UMBRAL_CRITICAL) return Severidad.CRITICAL;
        if (desviacion > UMBRAL_WARNING)  return Severidad.WARNING;
        return Severidad.INFO;
    }

    private AlertType resolverTipoMin(TipoSensor tipoSensor) {
        return switch (tipoSensor) {
            case HUMEDAD_SUELO, HUMEDAD_AIRE -> AlertType.HUMEDAD_BAJA;
            case TEMPERATURA -> AlertType.TEMPERATURA_BAJA;
            case LLUVIA -> AlertType.HUMEDAD_BAJA;
        };
    }

    private AlertType resolverTipoMax(TipoSensor tipoSensor) {
        return switch (tipoSensor) {
            case HUMEDAD_SUELO, HUMEDAD_AIRE -> AlertType.HUMEDAD_ALTA;
            case TEMPERATURA -> AlertType.TEMPERATURA_ALTA;
            case LLUVIA -> AlertType.LLUVIA_INTENSA;
        };
    }

    /**
     * Resultado de la evaluación de un umbral.
     */
    public record EvaluationResult(
            AlertType tipo,
            Severidad severidad,
            String mensaje,
            Double umbralSuperado
    ) {}
}