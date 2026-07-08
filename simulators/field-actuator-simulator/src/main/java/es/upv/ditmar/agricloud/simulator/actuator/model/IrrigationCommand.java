package es.upv.ditmar.agricloud.simulator.actuator.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class IrrigationCommand {
    private ActuatorAction accion;
    private Integer duracionMinutos;
    private String comandoId;       // opcional — puede ser null
    private Instant occurredAt;
}