# CLAUDE.md — Field Actuator Simulator

## Descripción

Simula un actuador físico en el campo (bomba de riego o válvula).
Se suscribe a MQTT para recibir comandos del Edge AI Service,
los ejecuta simulando el comportamiento del actuador y publica
confirmaciones de vuelta.

**Puerto:** ninguno (no tiene API REST)
**Paquete base:** `es.upv.ditmar.agricloud.simulator.actuator`
**Base de datos:** Ninguna

---

## Dependencias Maven

```xml
<dependencies>
    <dependency>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-actuator</artifactId>
    </dependency>
    <dependency>
        <groupId>org.projectlombok</groupId>
        <artifactId>lombok</artifactId>
        <optional>true</optional>
    </dependency>
    <!-- MQTT para recibir comandos y publicar confirmaciones -->
    <dependency>
        <groupId>org.springframework.integration</groupId>
        <artifactId>spring-integration-mqtt</artifactId>
    </dependency>
    <dependency>
        <groupId>org.eclipse.paho</groupId>
        <artifactId>org.eclipse.paho.client.mqttv3</artifactId>
        <version>1.2.5</version>
    </dependency>
</dependencies>
```

**Nota:** No usa ULID — no tiene base de datos ni entidades JPA.

---

## Tópicos MQTT

### Suscrito (recibe comandos):
```
/field/{tenantId}/{fincaId}/{parcelaId}/actuator/{deviceId}/command
```

### Publica (confirmaciones y estado):
```
/field/{tenantId}/{fincaId}/{parcelaId}/actuator/{deviceId}/confirm
/field/{tenantId}/{fincaId}/{parcelaId}/actuator/{deviceId}/status
```

---

## Payload de Comando Recibido

```json
{
  "accion": "RIEGO_ON",
  "duracionMinutos": 15,
  "comandoId": "ulid",
  "timestamp": "2026-06-01T10:00:00"
}
```

### Acciones soportadas:
| Acción | Descripción |
|---|---|
| `RIEGO_ON` | Activar riego durante N minutos |
| `RIEGO_OFF` | Detener riego inmediatamente |
| `STATUS` | Solicitar estado actual del actuador |

---

## Payload de Confirmación Publicado

```json
{
  "comandoId": "ulid",
  "accion": "RIEGO_ON",
  "resultado": "EJECUTADO",
  "deviceId": "BOMBA-01",
  "estadoActual": "ACTIVO",
  "timestamp": "2026-06-01T10:00:05"
}
```

### Resultados posibles:
| Resultado | Descripción |
|---|---|
| `EJECUTADO` | Comando ejecutado correctamente |
| `FALLIDO` | Fallo simulado (según failure-probability) |
| `IGNORADO` | Comando desconocido o inválido |

---

## Estructura de Paquetes

```
es.upv.ditmar.agricloud.simulator.actuator/
├── FieldActuatorSimulatorApplication.java
├── config/
│   └── MqttActuatorConfig.java         — configura canal MQTT entrada y salida
├── mqtt/
│   ├── CommandSubscriber.java          — suscrito al tópico command, parsea y delega
│   └── ConfirmPublisher.java           — publica confirmación en tópico confirm
├── service/
│   └── ActuatorService.java            — ejecuta el comando, simula fallo, actualiza estado
└── model/
    ├── ActuatorState.java              — estado actual: INACTIVO | ACTIVO | FALLO
    ├── IrrigationCommand.java          — payload recibido: accion, duracionMinutos, comandoId
    ├── IrrigationConfirmation.java     — payload enviado: comandoId, resultado, estadoActual
    └── ActuatorAction.java             — enum: RIEGO_ON | RIEGO_OFF | STATUS
```

---

## Implementación ActuatorService

```java
@Service
public class ActuatorService {

    @Value("${simulator.failure-probability:0.05}")
    private double failureProbability;

    private ActuatorState estadoActual = ActuatorState.INACTIVO;
    private ScheduledFuture<?> riegoTimer;

    @Autowired
    private ConfirmPublisher confirmPublisher;

    public void ejecutar(IrrigationCommand comando) {
        // Simular fallo aleatorio
        if (Math.random() < failureProbability) {
            estadoActual = ActuatorState.FALLO;
            confirmPublisher.publish(IrrigationConfirmation.fallido(comando));
            return;
        }

        switch (comando.getAccion()) {
            case RIEGO_ON -> activarRiego(comando);
            case RIEGO_OFF -> detenerRiego(comando);
            case STATUS -> publicarEstado(comando);
        }
    }

    private void activarRiego(IrrigationCommand comando) {
        estadoActual = ActuatorState.ACTIVO;
        confirmPublisher.publish(IrrigationConfirmation.ejecutado(comando, estadoActual));

        // Programar apagado automático tras duracionMinutos
        // (simulado con ScheduledExecutorService)
        scheduleOff(comando.getDuracionMinutos());
    }

    private void detenerRiego(IrrigationCommand comando) {
        estadoActual = ActuatorState.INACTIVO;
        if (riegoTimer != null) riegoTimer.cancel(false);
        confirmPublisher.publish(IrrigationConfirmation.ejecutado(comando, estadoActual));
    }

    private void publicarEstado(IrrigationCommand comando) {
        confirmPublisher.publishStatus(estadoActual);
    }
}
```

---

## Reglas de Implementación

1. **Un solo actuador por instancia** — representa un dispositivo físico único
2. **Fallo simulado** — `failure-probability` define la probabilidad de fallo (0.0-1.0, default 0.05 = 5%)
3. **Apagado automático** — `RIEGO_ON` con `duracionMinutos` se apaga automáticamente tras ese tiempo
4. **Estado en memoria** — el estado del actuador se mantiene en memoria, no en BD
5. **Sin ULID** — no tiene base de datos
6. **`comandoId`** — siempre incluir en la confirmación para trazabilidad

---

## application.yaml

```yaml
spring:
  application:
    name: field-actuator-simulator

mqtt:
  broker:
    url: ${MQTT_BROKER_URL:tcp://localhost:1883}
    client-id: field-actuator-simulator-${TENANT_ID:tenant-demo-01}-${FINCA_ID:finca-01}-${PARCELA_ID:parcela-01}-${DEVICE_ID:BOMBA-01}
    username: ${MQTT_USERNAME:}
    password: ${MQTT_PASSWORD:}

simulator:
  tenant-id: ${TENANT_ID:tenant-demo-01}
  finca-id: ${FINCA_ID:finca-01}
  parcela-id: ${PARCELA_ID:parcela-01}
  device-id: ${DEVICE_ID:BOMBA-01}
  failure-probability: ${FAILURE_PROBABILITY:0.05}

management:
  endpoints:
    web:
      exposure:
        include: health,info

logging:
  level:
    es.upv.ditmar: DEBUG
    org.springframework.integration.mqtt: INFO
```
