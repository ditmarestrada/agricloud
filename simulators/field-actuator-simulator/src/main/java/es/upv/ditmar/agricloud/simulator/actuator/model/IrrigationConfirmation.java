package es.upv.ditmar.agricloud.simulator.actuator.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class IrrigationConfirmation {
    private String comandoId;
    private ActuatorAction accion;
    private String resultado;
    private String deviceId;
    private ActuatorState estadoActual;
    private Instant occurredAt;

    public static IrrigationConfirmation ejecutado(
            IrrigationCommand comando, ActuatorState estado, String deviceId) {
        return IrrigationConfirmation.builder()
                .comandoId(comando.getComandoId())
                .accion(comando.getAccion())
                .resultado("EJECUTADO")
                .deviceId(deviceId)
                .estadoActual(estado)
                .occurredAt(Instant.now())
                .build();
    }

    public static IrrigationConfirmation fallido(
            IrrigationCommand comando, String deviceId) {
        return IrrigationConfirmation.builder()
                .comandoId(comando.getComandoId())
                .accion(comando.getAccion())
                .resultado("FALLIDO")
                .deviceId(deviceId)
                .estadoActual(ActuatorState.FALLO)
                .occurredAt(Instant.now())
                .build();
    }

    public static IrrigationConfirmation ignorado(
            IrrigationCommand comando, String deviceId) {
        return IrrigationConfirmation.builder()
                .comandoId(comando.getComandoId())
                .accion(comando.getAccion())
                .resultado("IGNORADO")
                .deviceId(deviceId)
                .estadoActual(ActuatorState.INACTIVO)
                .occurredAt(Instant.now())
                .build();
    }
}