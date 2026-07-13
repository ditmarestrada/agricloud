package es.upv.ditmar.agricloud.edge.ai.inference;

import es.upv.ditmar.agricloud.edge.ai.dto.InternalReadingEvent;
import es.upv.ditmar.agricloud.edge.ai.model.*;
import es.upv.ditmar.agricloud.edge.ai.mqtt.ActuatorCommandPublisher;
import es.upv.ditmar.agricloud.edge.ai.mqtt.AlertPublisher;
import es.upv.ditmar.agricloud.edge.ai.repository.EdgeAlertRepository;
import es.upv.ditmar.agricloud.edge.ai.repository.IrrigationDecisionRepository;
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
    private final IrrigationDecisionRepository irrigationDecisionRepository;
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
                        .fincaId(event.getFincaId())
                        .parcelaId(event.getParcelaId())
                        .deviceId(event.getDeviceId())
                        .tipoSensor(event.getTipoSensor())
                        .valor(event.getValor())
                        .unidad(event.getUnidad())
                        .confianza(result.getConfianza())
                        .accionTomada("RIEGO_ON")
                        .occurredAt(event.getOccurredAt())
                        .build();
                EdgeAlert saved = edgeAlertRepository.save(alert);
                
                event.setAccionTomada(alert.getAccionTomada());

                // 2. Persistir decisión de riego
                persistirDecision(event, result, DecisionRiego.CRITICO);

                // 3. Comando al actuador
                actuatorCommandPublisher.publish(
                        event.getTenantId(), event.getFincaId(),
                        event.getParcelaId(), event.getDeviceId(),
                        "RIEGO_ON", result.getDuracionMinutos(),
                        event.getOccurredAt());

                // 4. Alerta hacia Edge Sync
                alertPublisher.publish(saved.getId(), event, result.getConfianza());

                log.warn("CRÍTICO — device={} valor={} — riego activado {} min",
                        event.getDeviceId(), event.getValor(), result.getDuracionMinutos());
            }
            case REGAR -> {
                // 1. Persistir decisión de riego
                persistirDecision(event, result, DecisionRiego.REGAR);

                // 2. Comando al actuador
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

    private void persistirDecision(InternalReadingEvent event,
                                   IrrigationResult result,
                                   DecisionRiego decision) {
        IrrigationDecision irrigationDecision = IrrigationDecision.builder()
                .tenantId(event.getTenantId())
                .fincaId(event.getFincaId())
                .parcelaId(event.getParcelaId())
                .deviceId(event.getDeviceId())
                .decision(decision)
                .duracionMinutos(result.getDuracionMinutos())
                .confianza(result.getConfianza())
                .occurredAt(event.getOccurredAt())
                .build();
        irrigationDecisionRepository.save(irrigationDecision);
    }
}