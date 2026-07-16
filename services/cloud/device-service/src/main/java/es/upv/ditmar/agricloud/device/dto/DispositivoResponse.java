package es.upv.ditmar.agricloud.device.dto;

import es.upv.ditmar.agricloud.device.model.EstadoDispositivo;
import es.upv.ditmar.agricloud.device.model.SubtipoDispositivo;
import es.upv.ditmar.agricloud.device.model.TipoDispositivo;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DispositivoResponse {

    private String id;
    private String tenantId;
    private String parcelaId;
    private String fincaId;
    private String nombre;
    private TipoDispositivo tipo;
    private SubtipoDispositivo subtipo;
    private EstadoDispositivo estado;
    private GeoJsonPoint coordenadas;
    private Double umbralMinimo;
    private Double umbralMaximo;
    private String descripcion;
    private Instant createdAt;
    private Instant updatedAt;
}