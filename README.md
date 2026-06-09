# agricloud

Plataforma SaaS Multi-Tenant basada en Microservicios e IoT Edge-Cloud para la
Gestión Inteligente de Cultivos de Pequeños Agricultores en España.

**TFM — Máster Universitario en Ingeniería y Tecnología de Sistemas Software (MUITSS)**
**Universitat Politècnica de València — Junio 2026**

## Arquitectura

El sistema se organiza en tres capas:
- **Campo**: simuladores Spring Boot que publican datos MQTT cada 30s
- **Edge**: K3s local con Mosquitto, TimescaleDB, inferencia TFLite autónoma
- **Cloud**: K3s en Oracle Cloud Free Tier con 6 microservicios + API Gateway

## Stack Tecnológico

| Capa | Tecnología |
|---|---|
| Microservicios | Java 21 + Spring Boot 3.x |
| API Gateway | Spring Cloud Gateway + NGINX |
| Autenticación | Spring Security + JWT |
| MQTT cloud | EMQX |
| MQTT edge | Mosquitto |
| Mensajería | RabbitMQ |
| BD relacional | PostgreSQL + PostGIS |
| BD temporal | TimescaleDB |
| IA edge | TensorFlow Lite Java API |
| Orquestación | K3s (cloud + edge) |
| Frontend | Angular 21 + Leaflet.js + Chart.js |

## Inicio Rápido

### 1. Configurar secrets
```bash
cp .env.example .env
# Editar .env con valores reales
# Rellenar los secret.yaml en k8s/ antes de aplicar
```

### 2. Desplegar infraestructura cloud
```bash
kubectl apply -f k8s/cloud/namespace.yaml
kubectl apply -f k8s/cloud/rbac/
kubectl apply -f k8s/cloud/infra/postgres/
kubectl apply -f k8s/cloud/infra/timescaledb/
kubectl apply -f k8s/cloud/infra/rabbitmq/
kubectl apply -f k8s/cloud/infra/emqx/
kubectl apply -f k8s/cloud/infra/nginx/
```

### 3. Desplegar un microservicio
```bash
./scripts/deploy.sh auth-service cloud
```

### 4. Desplegar infraestructura edge
```bash
kubectl apply -f k8s/edge/namespace.yaml
kubectl apply -f k8s/edge/infra/mosquitto/
kubectl apply -f k8s/edge/infra/timescaledb/
```

## Documentación

- [Arquitectura](docs/arquitectura.md)
- [Modelo de datos](docs/modelo-datos.md)
- [Tópicos MQTT](docs/mqtt-topics.md)
- [Guía de despliegue](docs/despliegue.md)
