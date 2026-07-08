package es.upv.ditmar.agricloud.simulator.actuator.service;

import es.upv.ditmar.agricloud.simulator.actuator.model.ActuatorState;
import es.upv.ditmar.agricloud.simulator.actuator.model.IrrigationCommand;
import es.upv.ditmar.agricloud.simulator.actuator.model.IrrigationConfirmation;
import es.upv.ditmar.agricloud.simulator.actuator.mqtt.ConfirmPublisher;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
@RequiredArgsConstructor
public class ActuatorService {

    private final ConfirmPublisher confirmPublisher;

    @Value("${simulator.failure-probability:0.05}")
    private double failureProbability;

    @Value("${simulator.device-id}")
    private String deviceId;

    private ActuatorState estadoActual = ActuatorState.INACTIVO;
    private ScheduledFuture<?> riegoTimer;

    private final ScheduledExecutorService scheduler =
            Executors.newSingleThreadScheduledExecutor();

    public void ejecutar(IrrigationCommand comando) {
        if (comando.getAccion() == null) {
            log.warn("Comando sin acción — ignorado");
            confirmPublisher.publish(
                    IrrigationConfirmation.ignorado(comando, deviceId));
            return;
        }

        // Simular fallo aleatorio
        if (Math.random() < failureProbability) {
            estadoActual = ActuatorState.FALLO;
            log.warn("Fallo simulado — device={} accion={}", deviceId, comando.getAccion());
            confirmPublisher.publish(
                    IrrigationConfirmation.fallido(comando, deviceId));
            return;
        }

        switch (comando.getAccion()) {
            case RIEGO_ON  -> activarRiego(comando);
            case RIEGO_OFF -> detenerRiego(comando);
            case STATUS    -> publicarEstado(comando);
        }
    }

    private void activarRiego(IrrigationCommand comando) {
        // Cancelar timer anterior si había uno
        if (riegoTimer != null && !riegoTimer.isDone()) {
            riegoTimer.cancel(false);
        }

        estadoActual = ActuatorState.ACTIVO;
        log.info("Riego activado — device={} duracion={}min",
                deviceId, comando.getDuracionMinutos());

        confirmPublisher.publish(
                IrrigationConfirmation.ejecutado(comando, estadoActual, deviceId));

        // Apagado automático tras duracionMinutos
        int duracion = comando.getDuracionMinutos() != null
                ? comando.getDuracionMinutos() : 30;

        riegoTimer = scheduler.schedule(() -> {
            estadoActual = ActuatorState.INACTIVO;
            log.info("Riego finalizado automáticamente — device={}", deviceId);
            confirmPublisher.publishStatus(estadoActual);
        }, duracion, TimeUnit.MINUTES);
    }

    private void detenerRiego(IrrigationCommand comando) {
        if (riegoTimer != null && !riegoTimer.isDone()) {
            riegoTimer.cancel(false);
        }
        estadoActual = ActuatorState.INACTIVO;
        log.info("Riego detenido — device={}", deviceId);
        confirmPublisher.publish(
                IrrigationConfirmation.ejecutado(comando, estadoActual, deviceId));
    }

    private void publicarEstado(IrrigationCommand comando) {
        log.debug("Estado solicitado — device={} estado={}", deviceId, estadoActual);
        confirmPublisher.publishStatus(estadoActual);
    }
}