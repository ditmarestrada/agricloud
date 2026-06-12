# CLAUDE.md — AgriCloud Platform

## Descripción del Proyecto

Plataforma SaaS Multi-Tenant basada en Microservicios e IoT Edge-Cloud para la
Gestión Inteligente de Cultivos de Pequeños Agricultores en España.

**TFM — MUITSS — Universitat Politècnica de València — 2026**
**Autor: Ditmar**

---

## Stack Tecnológico

| Capa | Tecnología |
|---|---|
| Microservicios cloud y edge | Java 21 + Spring Boot 3.5.14 |
| API Gateway | Spring Cloud Gateway MVC + NGINX |
| Autenticación | Spring Security + JWT (jjwt 0.12.6) |
| MQTT cloud | EMQX 5.7 |
| MQTT edge | Mosquitto 2.0 |
| Mensajería interna | RabbitMQ 3.13 |
| BD relacional | PostgreSQL 16 + PostGIS |
| BD series temporales | TimescaleDB (latest-pg16) |
| IA edge | TensorFlow Lite Java API |
| Orquestación | K3s (cloud + edge) |
| Frontend | Angular 21 + Leaflet.js + Angular Material + Chart.js |
| Comunicación tiempo real | WebSockets (Spring WebSocket) |

---

## Convenciones de Paquetes Java

```
es.upv.ditmar.agricloud.<modulo>
```

| Servicio | Paquete base |
|---|---|
| Auth Service | `es.upv.ditmar.agricloud.auth` |
| Farm Service | `es.upv.ditmar.agricloud.farm` |
| Device Service | `es.upv.ditmar.agricloud.device` |
| Telemetry Service | `es.upv.ditmar.agricloud.telemetry` |
| Alert Service | `es.upv.ditmar.agricloud.alert` |
| AI Model Service | `es.upv.ditmar.agricloud.aimodel` |
| API Gateway | `es.upv.ditmar.agricloud.gateway` |
| Edge Ingestion | `es.upv.ditmar.agricloud.edge.ingestion` |
| Edge AI | `es.upv.ditmar.agricloud.edge.ai` |
| Edge Sync | `es.upv.ditmar.agricloud.edge.sync` |
| Sensor Simulator | `es.upv.ditmar.agricloud.simulator.sensor` |
| Actuator Simulator | `es.upv.ditmar.agricloud.simulator.actuator` |

---

## Estructura del Monorepo

```
agricloud/
├── services/
│   ├── cloud/
│   │   ├── auth-service/
│   │   ├── farm-service/
│   │   ├── device-service/
│   │   ├── telemetry-service/
│   │   ├── alert-service/
│   │   ├── ai-model-service/
│   │   └── api-gateway/
│   └── edge/
│       ├── edge-ingestion/
│       ├── edge-ai/
│       └── edge-sync/
├── simulators/
│   ├── field-sensor-simulator/
│   └── field-actuator-simulator/
├── frontend/
├── k8s/
│   ├── cloud/
│   └── edge/
├── models/
├── docs/
└── scripts/
```

---

## Modelo de Datos Core

```
Agricultor (Tenant)
  └── Finca (1..N)
       ├── nombre, descripcion, ubicacion
       ├── poligono geoespacial (GeoJSON/PostGIS)
       └── Parcela (1..N por finca)
            ├── nombre, tipo_cultivo
            ├── poligono geoespacial (GeoJSON/PostGIS)
            └── Dispositivo (1..N por parcela)
                 ├── tipo: SENSOR | ACTUADOR
                 ├── subtipo: HUMEDAD_SUELO | TEMPERATURA |
                 │   HUMEDAD_AIRE | LLUVIA | VALVULA | BOMBA
                 ├── coordenadas GPS (Point PostGIS)
                 ├── estado: REGISTRADO | CONFIGURADO | ACTIVO | INACTIVO | FALLO
                 └── umbrales de alerta configurables
```

**Multi-tenant:** Cada entidad tiene `tenant_id`. Todos los repositorios filtran por el `tenant_id` extraído del JWT.

---

## Tópicos MQTT

### Campo → Edge (Mosquitto local)
```
/field/{tenantId}/{fincaId}/{parcelaId}/sensor/{deviceId}/soil_moisture
/field/{tenantId}/{fincaId}/{parcelaId}/sensor/{deviceId}/temperature
/field/{tenantId}/{fincaId}/{parcelaId}/sensor/{deviceId}/humidity_air
/field/{tenantId}/{fincaId}/{parcelaId}/sensor/{deviceId}/rainfall
```

### Edge → Actuadores
```
/field/{tenantId}/{fincaId}/{parcelaId}/actuator/{deviceId}/command
/field/{tenantId}/{fincaId}/{parcelaId}/actuator/{deviceId}/confirm
/field/{tenantId}/{fincaId}/{parcelaId}/actuator/{deviceId}/status
```

### Edge → Cloud (EMQX)
```
/edge/{tenantId}/alerts/critical
/edge/{tenantId}/aggregates/hourly
/edge/{tenantId}/summary/daily
```

### Cloud → Edge (OTA)
```
/cloud/{tenantId}/model/update
/cloud/{tenantId}/model/deploy
```

---

## Puertos Internos K8s

| Servicio | Puerto |
|---|---|
| API Gateway | 8080 |
| Auth Service | 8081 |
| Farm Service | 8082 |
| Device Service | 8083 |
| Telemetry Service | 8084 |
| Alert Service | 8085 |
| AI Model Service | 8086 |
| Edge Ingestion | 9081 |
| Edge AI | 9082 |
| Edge Sync | 9083 |
| Field Sensor Simulator | 9091 |
| Field Actuator Simulator | 9092 |

---

## Namespaces Kubernetes

| Entorno | Namespace |
|---|---|
| Cloud — infraestructura | `agricloud-infra` |
| Cloud — microservicios | `agricloud` |
| Edge — infraestructura | `agricloud-edge-infra` |
| Edge — microservicios | `agricloud-edge` |

---

## Flujo Completo de Datos

```
Field Sensor Simulator → MQTT → Mosquitto
                                    ↓
                         Edge Ingestion Service
                         (valida + TimescaleDB local)
                                    ↓
                         Edge AI Service
                         (inferencia TFLite → comando actuador)
                                    ↓
                         Edge Sync Service
                         ├── alertas críticas → INMEDIATO → EMQX cloud
                         ├── agregados horarios → CADA HORA → EMQX cloud
                         └── resumen diario → CADA DÍA → EMQX cloud
                                    ↓
                         Telemetry Service
                         (almacena TimescaleDB cloud + publica RabbitMQ)
                                    ↓
                         Alert Service
                         (evalúa umbrales + WebSocket → Angular)
```

---

## Imágenes Docker

```
ghcr.io/<usuario-github>/agricloud/<servicio>:latest
```

---

## Reglas Generales de Implementación

1. **Multi-tenant obligatorio** — todo repositorio filtra por `tenant_id`
2. **DTOs siempre** — nunca exponer entidades JPA directamente en la API
3. **application.yaml** — todas las configuraciones via variables de entorno con defaults
4. **Lombok** — usar `@Data`, `@Builder`, `@NoArgsConstructor`, `@AllArgsConstructor`
5. **Validation** — validar todos los DTOs de entrada con anotaciones Bean Validation
6. **Actuator** — todos los servicios exponen `/actuator/health`
7. **Sin CI/CD** — despliegue manual con `scripts/deploy.sh`
8. **ULID en lugar de UUID** — todos los IDs y tenant_ids se generan con `UlidCreator.getUlid().toString()` via `@PrePersist`. Nunca usar `@GeneratedValue(strategy = GenerationType.UUID)`. ULID es ordenable cronológicamente y tiene mejor rendimiento de indexación en PostgreSQL.

```xml
<!-- Añadir en todos los microservicios -->
<dependency>
    <groupId>com.github.f4b6a3</groupId>
    <artifactId>ulid-creator</artifactId>
    <version>5.2.3</version>
</dependency>
```
