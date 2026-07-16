package es.upv.ditmar.agricloud.alert.websocket;

import es.upv.ditmar.agricloud.alert.dto.AlertNotification;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class AlertWebSocketPublisher {

    private final SimpMessagingTemplate messagingTemplate;

    public void publish(String tenantId, AlertNotification notification) {
        String destination = "/topic/alerts/" + tenantId;
        messagingTemplate.convertAndSend(destination, notification);
        log.info("WebSocket publicado → {} tipo={} severidad={}",
                destination, notification.getTipoAlerta().name(), notification.getSeveridad());
    }
}