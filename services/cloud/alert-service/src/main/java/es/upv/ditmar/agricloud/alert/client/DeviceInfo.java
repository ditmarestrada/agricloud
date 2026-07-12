package es.upv.ditmar.agricloud.alert.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class DeviceInfo {
    private String id;
    private String tipo;    // "SENSOR" | "ACTUADOR"
    private String subtipo; // "TEMPERATURA", "HUMEDAD_SUELO", ...
}