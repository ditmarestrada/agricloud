package es.upv.ditmar.agricloud.edge.ai.scheduler;

import es.upv.ditmar.agricloud.edge.ai.repository.SensorReadingRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

@Slf4j
@Component
@RequiredArgsConstructor
public class StartupRecoveryService {

    private final SensorReadingRepository sensorReadingRepository;
    private final HourlyAggregateScheduler hourlyAggregateScheduler;

    @EventListener(ApplicationReadyEvent.class)
    public void onStartup() {
        log.info("Verificando lecturas pendientes de agregar...");

        Instant ahoraHora = Instant.now().truncatedTo(ChronoUnit.HOURS);

        boolean hayPendientes = sensorReadingRepository
                .existsByAgregadoFalseAndOccurredAtBefore(ahoraHora);

        if (hayPendientes) {
            log.warn("Detectadas lecturas sin agregar — posible reinicio previo. Recalculando...");
            hourlyAggregateScheduler.calcularDesdeDB(ahoraHora);
        } else {
            log.info("Sin lecturas pendientes — arranque limpio");
        }
    }
}