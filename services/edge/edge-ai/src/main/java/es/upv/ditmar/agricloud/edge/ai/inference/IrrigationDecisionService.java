package es.upv.ditmar.agricloud.edge.ai.inference;

import es.upv.ditmar.agricloud.edge.ai.dto.EdgeAlertEvent;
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
import org.springframework.beans.factory.annotation.Value;

@Slf4j
@Service
@RequiredArgsConstructor
public class IrrigationDecisionService {

    private final InferenceEngine inferenceEngine;
    private final EdgeAlertRepository edgeAlertRepository;
    private final IrrigationDecisionRepository irrigationDecisionRepository;
    private final ActuatorCommandPublisher actuatorCommandPublisher;
    private final AlertPublisher alertPublisher;

    @Value("${irrigation.actuator-device-id}")
    private String irrigationActuatorDeviceId;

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
                        .tipoAlerta(TipoAlerta.IRRIGATION_ALERT)
                        .severidad(Severidad.CRITICAL)
                        .valor(event.getValor())
                        .unidad(event.getUnidad())
                        .confianza(result.getConfianza())
                        .decision(result.getDecision())
                        .accionTomada(AccionTomada.RIEGO_ON)
                        .duracionMinutos(result.getDuracionMinutos())
                        .occurredAt(event.getOccurredAt())
                        .build();
                EdgeAlert saved = edgeAlertRepository.save(alert);

                // 2. Persistir decisión de riego
                persistirDecision(event, result, DecisionRiego.CRITICO, AccionTomada.RIEGO_ON);

                // 3. Comando al actuador
                actuatorCommandPublisher.publish(
                        event.getTenantId(), event.getFincaId(),
                        event.getParcelaId(), irrigationActuatorDeviceId,
                        AccionTomada.RIEGO_ON.name(), result.getDuracionMinutos(),
                        event.getOccurredAt());

                // 4. Alerta hacia Edge Sync

                EdgeAlertEvent alertEvent = EdgeAlertEvent.builder()
                        .id(saved.getId())
                        .tenantId(event.getTenantId())
                        .fincaId(event.getFincaId())
                        .parcelaId(event.getParcelaId())
                        .deviceId(event.getDeviceId())
                        .tipoSensor(event.getTipoSensor())
                        .valor(event.getValor())
                        .unidad(event.getUnidad())
                        .tipoAlerta(alert.getTipoAlerta().name())
                        .severidad(alert.getSeveridad().name())
                        .confianza(result.getConfianza())
                        .decision(result.getDecision().name())
                        .accionTomada(alert.getAccionTomada().name())
                        .duracionMinutos(result.getDuracionMinutos())
                        .occurredAt(event.getOccurredAt())
                        .build();
                
                alertPublisher.publish(alertEvent);
                
                log.warn("CRÍTICO — sensor={} valor={} — riego activado en actuador={} durante {} min",
                        event.getDeviceId(), event.getValor(), irrigationActuatorDeviceId,
                        result.getDuracionMinutos());
            }
            case REGAR -> {
                // 1. Persistir decisión de riego
                persistirDecision(event, result, DecisionRiego.REGAR, AccionTomada.RIEGO_ON);

                // 2. Comando al actuador
                actuatorCommandPublisher.publish(
                        event.getTenantId(), event.getFincaId(),
                        event.getParcelaId(), event.getDeviceId(),
                        AccionTomada.RIEGO_ON.name(), result.getDuracionMinutos(),
                        event.getOccurredAt());
                
                log.info("REGAR — sensor={} valor={} — riego activado en actuador={} durante {} min",
                        event.getDeviceId(), event.getValor(), irrigationActuatorDeviceId,
                        result.getDuracionMinutos());
            }
            case NO_REGAR ->
                    log.debug("NO_REGAR — device={} valor={}", event.getDeviceId(), event.getValor());
        }
    }

    private void persistirDecision(InternalReadingEvent event,
                                   IrrigationResult result,
                                   DecisionRiego decision,
                                   AccionTomada accionTomada) {
        IrrigationDecision irrigationDecision = IrrigationDecision.builder()
                .tenantId(event.getTenantId())
                .fincaId(event.getFincaId())
                .parcelaId(event.getParcelaId())
                .deviceId(event.getDeviceId())
                .decision(decision)
                .accionTomada(accionTomada)
                .duracionMinutos(result.getDuracionMinutos())
                .confianza(result.getConfianza())
                .occurredAt(event.getOccurredAt())
                .build();
        irrigationDecisionRepository.save(irrigationDecision);
    }
}