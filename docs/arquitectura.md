# Arquitectura del Sistema

## Diagrama de capas

```
┌─────────────────────────────────────────────┐
│  CLOUD — Oracle Cloud Free Tier (K3s)       │
│  Auth · Farm · Device · Telemetry           │
│  Alert · AI Model · API Gateway             │
│  PostgreSQL+PostGIS · TimescaleDB           │
│  RabbitMQ · EMQX · NGINX                   │
└───────────────────┬─────────────────────────┘
                    │ MQTT / REST
┌───────────────────▼─────────────────────────┐
│  EDGE — K3s local (gateway explotación)     │
│  Edge Ingestion · Edge AI · Edge Sync       │
│  Mosquitto · TimescaleDB edge               │
└───────────────────┬─────────────────────────┘
                    │ MQTT local
┌───────────────────▼─────────────────────────┐
│  CAMPO — Simuladores Spring Boot            │
│  Field Sensor Simulator                     │
│  Field Actuator Simulator                   │
└─────────────────────────────────────────────┘
```

## Flujo de datos

1. Sensor publica lectura MQTT cada 30s → Mosquitto edge
2. Edge Ingestion valida y almacena en TimescaleDB local
3. Edge AI ejecuta inferencia TFLite → decide riego → comando actuador
4. Edge Sync envía al cloud: alertas (inmediato), agregados (horario), resumen (diario)
5. Telemetry Service recibe via EMQX → almacena en TimescaleDB cloud
6. Alert Service evalúa umbrales → notifica via WebSocket al dashboard
