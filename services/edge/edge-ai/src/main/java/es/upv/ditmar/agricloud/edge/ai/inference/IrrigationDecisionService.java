package es.upv.ditmar.agricloud.edge.ai.inference;

import es.upv.ditmar.agricloud.edge.ai.dto.InternalReadingEvent;
import es.upv.ditmar.agricloud.edge.ai.model.EdgeAlert;
import es.upv.ditmar.agricloud.edge.ai.mqtt.ActuatorCommandPublisher;
import es.upv.ditmar.agricloud.edge.ai.mqtt.AlertPublisher;
import es.upv.ditmar.agricloud.edge.ai.repository.EdgeAlertRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class IrrigationDecisionService {

    private final InferenceEngine inferenceEngine;
    private final EdgeAlertRepository edgeAlertRepository;
    private final ActuatorCommandPublisher actuatorCommandPublisher;
    private final AlertPublisher alertPublisher;

    @Transactional
    public void process(InternalReadingEvent event) {
        IrrigationResult result = inferenceEngine.run(event.getValor(), event.getTipoSensor());

        log.debug("Inferencia — device={} tipo={} valor={} decision={} confianza={}",
                event.getDeviceId(), event.getTipoSensor(), event.getValor(),
                result.getDecision(), result.getConfianza());

        switch (result.getDecision()) {
            case CRITICO -> {
                // 1. Persistir alerta ANTES de publicar MQTT
                EdgeAlert alert = EdgeAlert.builder()
                        .tenantId(event.getTenantId())
                        .parcelaId(event.getParcelaId())
                        .deviceId(event.getDeviceId())
                        .tipoSensor(event.getTipoSensor())
                        .valor(event.getValor())
                        .confianza(result.getConfianza())
                        .accionTomada("RIEGO_ON")
                        .occurredAt(event.getOccurredAt())
                        .build();
                edgeAlertRepository.save(alert);

                // 2. Comando al actuador
                actuatorCommandPublisher.publish(
                        event.getTenantId(), event.getFincaId(),
                        event.getParcelaId(), event.getDeviceId(),
                        "RIEGO_ON", result.getDuracionMinutos(),
                        event.getOccurredAt());

                // 3. Alerta hacia Edge Sync
                alertPublisher.publish(event, result.getConfianza());

                log.warn("CRÍTICO — device={} valor={} — riego activado {} min",
                        event.getDeviceId(), event.getValor(), result.getDuracionMinutos());
            }
            case REGAR -> {
                actuatorCommandPublisher.publish(
                        event.getTenantId(), event.getFincaId(),
                        event.getParcelaId(), event.getDeviceId(),
                        "RIEGO_ON", result.getDuracionMinutos(),
                        event.getOccurredAt());

                log.info("REGAR — device={} valor={} — riego activado {} min",
                        event.getDeviceId(), event.getValor(), result.getDuracionMinutos());
            }
            case NO_REGAR ->
                    log.debug("NO_REGAR — device={} valor={}", event.getDeviceId(), event.getValor());
        }
    }
}