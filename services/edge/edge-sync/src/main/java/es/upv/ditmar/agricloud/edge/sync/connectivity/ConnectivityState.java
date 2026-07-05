package es.upv.ditmar.agricloud.edge.sync.connectivity;

import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.concurrent.atomic.AtomicBoolean;

@Component
public class ConnectivityState {

    private final AtomicBoolean online = new AtomicBoolean(false);
    private volatile Instant inicioOffline;

    public boolean isOnline() {
        return online.get();
    }

    public void setOnline(boolean estado) {
        online.set(estado);
    }

    public void marcarInicioOffline() {
        this.inicioOffline = Instant.now();
    }

    public Long getDuracionOfflineMs() {
        if (inicioOffline == null) return null;
        return Instant.now().toEpochMilli() - inicioOffline.toEpochMilli();
    }
}