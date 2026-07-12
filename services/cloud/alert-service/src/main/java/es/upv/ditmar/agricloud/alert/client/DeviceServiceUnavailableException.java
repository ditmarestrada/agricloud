package es.upv.ditmar.agricloud.alert.client;

public class DeviceServiceUnavailableException extends RuntimeException {
    public DeviceServiceUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}