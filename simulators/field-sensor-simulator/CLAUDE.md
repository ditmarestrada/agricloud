# CLAUDE.md — Field Sensor Simulator

## Descripción

Simula un dispositivo sensor físico en el campo.
Publica lecturas MQTT periódicas a Mosquitto (broker edge local)
simulando 4 tipos de sensores: humedad del suelo, temperatura,
humedad del aire y lluvia. Soporta 5 escenarios predefinidos
que representan condiciones meteorológicas típicas en España.

**Puerto:** ninguno (no tiene API REST)
**Paquete base:** `es.upv.ditmar.agricloud.simulator.sensor`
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
    <!-- MQTT para publicar lecturas de sensores -->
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

## Tópicos MQTT Publicados

```
/field/{tenantId}/{fincaId}/{parcelaId}/sensor/{deviceId}/soil_moisture
/field/{tenantId}/{fincaId}/{parcelaId}/sensor/{deviceId}/temperature
/field/{tenantId}/{fincaId}/{parcelaId}/sensor/{deviceId}/humidity_air
/field/{tenantId}/{fincaId}/{parcelaId}/sensor/{deviceId}/rainfall
```

### Payload JSON publicado:
```json
{
  "valor": 42.5,
  "unidad": "%",
  "timestamp": "2026-06-01T10:00:00",
  "deviceId": "SENSOR-01",
  "tipoSensor": "HUMEDAD_SUELO"
}
```

---

## Escenarios

| Escenario | Descripción | Humedad suelo | Temperatura | Humedad aire | Lluvia |
|---|---|---|---|---|---|
| `NORMAL` | Condiciones mediterráneas normales | 45-65% | 18-28°C | 40-60% | 0mm |
| `DROUGHT` | Sequía progresiva | 10-30% (bajando) | 28-38°C | 20-35% | 0mm |
| `HEAVY_RAIN` | Lluvia intensa | 75-95% (subiendo) | 14-20°C | 85-98% | 20-80mm |
| `FROST` | Helada inminente | 30-50% | -5-4°C | 60-80% | 0mm |
| `HEAT_WAVE` | Ola de calor | 15-35% (bajando rápido) | 38-45°C | 15-25% | 0mm |

---

## Estructura de Paquetes

```
es.upv.ditmar.agricloud.simulator.sensor/
├── FieldSensorSimulatorApplication.java
├── config/
│   └── MqttSensorConfig.java           — configura canal MQTT salida
├── scheduler/
│   └── SensorPublishScheduler.java     — @Scheduled cada N segundos publica las 4 lecturas
├── scenario/
│   ├── ScenarioStrategy.java           — interfaz: generaLectura(tipoSensor) → Double
│   ├── NormalScenario.java             — valores aleatorios en rangos normales
│   ├── DroughtScenario.java            — simula descenso progresivo de humedad
│   ├── HeavyRainScenario.java          — simula subida brusca de humedad y lluvia
│   ├── FrostScenario.java              — simula descenso de temperatura por debajo de 0°C
│   └── HeatWaveScenario.java           — simula temperatura extrema y pérdida de humedad
├── model/
│   ├── SensorState.java                — estado actual del simulador (humedad, temp, etc.)
│   ├── SensorReading.java              — payload a publicar: valor, unidad, timestamp, deviceId
│   └── TipoSensor.java                 — HUMEDAD_SUELO | TEMPERATURA | HUMEDAD_AIRE | LLUVIA
└── mqtt/
    └── SensorMqttPublisher.java        — construye tópico y publica payload JSON
```

---

## Implementación del Scheduler

```java
@Component
public class SensorPublishScheduler {

    @Value("${simulator.tenant-id}")
    private String tenantId;

    @Value("${simulator.finca-id}")
    private String fincaId;

    @Value("${simulator.parcela-id}")
    private String parcelaId;

    @Value("${simulator.device-id}")
    private String deviceId;

    @Value("${simulator.active-scenario}")
    private String activeScenario;

    @Autowired
    private SensorMqttPublisher publisher;

    @Scheduled(fixedDelayString = "${simulator.publish-interval-seconds:30}000")
    public void publish() {
        ScenarioStrategy scenario = ScenarioFactory.get(activeScenario);

        for (TipoSensor tipo : TipoSensor.values()) {
            Double valor = scenario.generaLectura(tipo);
            String unidad = tipo.getUnidad();

            SensorReading reading = SensorReading.builder()
                .valor(valor)
                .unidad(unidad)
                .timestamp(LocalDateTime.now())
                .deviceId(deviceId)
                .tipoSensor(tipo)
                .build();

            String topic = buildTopic(tipo);
            publisher.publish(topic, reading);
        }
    }

    private String buildTopic(TipoSensor tipo) {
        return String.format("/field/%s/%s/%s/sensor/%s/%s",
            tenantId, fincaId, parcelaId, deviceId, tipo.getMqttSuffix());
    }
}
```

---

## Implementación de Escenarios

```java
// Interfaz base
public interface ScenarioStrategy {
    Double generaLectura(TipoSensor tipo);
}

// Ejemplo: DroughtScenario
@Component
public class DroughtScenario implements ScenarioStrategy {
    private double humedadActual = 45.0; // empieza normal y baja progresivamente

    @Override
    public Double generaLectura(TipoSensor tipo) {
        return switch (tipo) {
            case HUMEDAD_SUELO -> {
                humedadActual = Math.max(10.0, humedadActual - (0.5 + Math.random()));
                yield humedadActual + (Math.random() * 2 - 1); // ±1 de ruido
            }
            case TEMPERATURA -> 28.0 + Math.random() * 10; // 28-38°C
            case HUMEDAD_AIRE -> 20.0 + Math.random() * 15; // 20-35%
            case LLUVIA -> 0.0;
        };
    }
}
```

---

## Unidades por TipoSensor

| TipoSensor | Unidad | mqttSuffix |
|---|---|---|
| HUMEDAD_SUELO | % | soil_moisture |
| TEMPERATURA | °C | temperature |
| HUMEDAD_AIRE | % | humidity_air |
| LLUVIA | mm | rainfall |

---

## Reglas de Implementación

1. **Un solo dispositivo por instancia** — el simulador representa un sensor físico único
2. **Estado progresivo** — los escenarios deben mantener estado entre publicaciones para simular evolución natural (no valores aleatorios independientes)
3. **Ruido gaussiano** — añadir pequeña variación aleatoria (±1-2%) para simular lecturas reales
4. **Sin ULID** — no tiene base de datos
5. **`@EnableScheduling`** en la clase principal

---

## application.yaml

```yaml
spring:
  application:
    name: field-sensor-simulator

mqtt:
  broker:
    url: ${MQTT_BROKER_URL:tcp://localhost:1883}
    client-id: field-sensor-simulator-${TENANT_ID:tenant-demo-01}-${FINCA_ID:finca-01}-${PARCELA_ID:parcela-01}-${DEVICE_ID:SENSOR-01}
    username: ${MQTT_USERNAME:}
    password: ${MQTT_PASSWORD:}

simulator:
  tenant-id: ${TENANT_ID:tenant-demo-01}
  finca-id: ${FINCA_ID:finca-01}
  parcela-id: ${PARCELA_ID:parcela-01}
  device-id: ${DEVICE_ID:SENSOR-01}
  publish-interval-seconds: ${PUBLISH_INTERVAL_SECONDS:30}
  # Escenarios: NORMAL | DROUGHT | HEAVY_RAIN | FROST | HEAT_WAVE
  active-scenario: ${ACTIVE_SCENARIO:NORMAL}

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
