package es.upv.ditmar.agricloud.edge.sync.exception;

public class CloudPublishException extends RuntimeException {
    public CloudPublishException(String message, Throwable cause) {
        super(message, cause);
    }
}