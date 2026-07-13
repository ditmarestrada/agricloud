#!/bin/bash
# =============================================================================
# apply-secrets.sh
# Lee el .env y crea todos los secrets en K8s (cloud + edge)
# Uso: cd agricloud && ./scripts/apply-secrets.sh
# =============================================================================

set -e

if [ ! -f .env ]; then
  echo "❌ No existe .env — copia .env.example y rellena los valores"
  exit 1
fi

source .env

GREEN='\033[0;32m'
BLUE='\033[0;34m'
NC='\033[0m'

log() { echo -e "${BLUE}▶ $1${NC}"; }
ok()  { echo -e "${GREEN}✔ $1${NC}"; }

# ============================================================
# CLOUD — Infraestructura
# ============================================================

log "PostgreSQL..."
kubectl create secret generic postgres-secret \
  --from-literal=POSTGRES_USER=$POSTGRES_USER \
  --from-literal=POSTGRES_PASSWORD=$POSTGRES_PASSWORD \
  --from-literal=POSTGRES_DB=$POSTGRES_DB \
  -n agricloud-infra --dry-run=client -o yaml | kubectl apply -f -
ok "postgres-secret"

log "TimescaleDB cloud..."
kubectl create secret generic timescaledb-secret \
  --from-literal=POSTGRES_USER=$TIMESCALE_USER \
  --from-literal=POSTGRES_PASSWORD=$TIMESCALE_PASSWORD \
  --from-literal=POSTGRES_DB=$TIMESCALE_DB \
  -n agricloud-infra --dry-run=client -o yaml | kubectl apply -f -
ok "timescaledb-secret"

log "RabbitMQ..."
kubectl create secret generic rabbitmq-secret \
  --from-literal=RABBITMQ_DEFAULT_USER=$RABBITMQ_USER \
  --from-literal=RABBITMQ_DEFAULT_PASS=$RABBITMQ_PASSWORD \
  -n agricloud-infra --dry-run=client -o yaml | kubectl apply -f -
ok "rabbitmq-secret"

log "EMQX..."
kubectl create secret generic emqx-secret \
  --from-literal=EMQX_DASHBOARD__DEFAULT_PASSWORD=$EMQX_ADMIN_PASSWORD \
  --from-literal=EMQX_CLOUD_USER=$EMQX_CLOUD_USER \
  --from-literal=EMQX_CLOUD_PASSWORD=$EMQX_CLOUD_PASSWORD \
  -n agricloud-infra --dry-run=client -o yaml | kubectl apply -f -
ok "emqx-secret"

# ============================================================
# CLOUD — Microservicios
# ============================================================

log "JWT..."
kubectl create secret generic jwt-secret \
  --from-literal=JWT_SECRET=$JWT_SECRET \
  --from-literal=JWT_EXPIRATION_MS=$JWT_EXPIRATION_MS \
  -n agricloud --dry-run=client -o yaml | kubectl apply -f -
ok "jwt-secret"

log "DB credentials (microservicios cloud)..."
kubectl create secret generic db-credentials \
  --from-literal=DB_USER=$POSTGRES_USER \
  --from-literal=DB_PASSWORD=$POSTGRES_PASSWORD \
  -n agricloud --dry-run=client -o yaml | kubectl apply -f -
ok "db-credentials"

log "TimescaleDB credentials (microservicios cloud)..."
kubectl create secret generic timescaledb-credentials \
  --from-literal=DB_USER=$TIMESCALE_USER \
  --from-literal=DB_PASSWORD=$TIMESCALE_PASSWORD \
  -n agricloud --dry-run=client -o yaml | kubectl apply -f -
ok "timescaledb-credentials"

log "RabbitMQ credentials (microservicios cloud)..."
kubectl create secret generic rabbitmq-credentials \
  --from-literal=RABBITMQ_USER=$RABBITMQ_USER \
  --from-literal=RABBITMQ_PASSWORD=$RABBITMQ_PASSWORD \
  -n agricloud --dry-run=client -o yaml | kubectl apply -f -
ok "rabbitmq-credentials"

log "EMQX credentials (microservicios cloud)..."
kubectl create secret generic emqx-credentials \
  --from-literal=MQTT_USERNAME=$EMQX_CLOUD_USER \
  --from-literal=MQTT_PASSWORD=$EMQX_CLOUD_PASSWORD \
  -n agricloud --dry-run=client -o yaml | kubectl apply -f -
ok "emqx-credentials"

# ============================================================
# EDGE — Infraestructura
# ============================================================

log "TimescaleDB edge..."
kubectl create secret generic timescaledb-edge-secret \
  --from-literal=POSTGRES_USER=$TIMESCALE_EDGE_USER \
  --from-literal=POSTGRES_PASSWORD=$TIMESCALE_EDGE_PASSWORD \
  --from-literal=POSTGRES_DB=$TIMESCALE_EDGE_DB \
  -n agricloud-edge-infra --dry-run=client -o yaml | kubectl apply -f -
ok "timescaledb-edge-secret"

log "Mosquitto..."
kubectl create secret generic mosquitto-secret \
  --from-literal=MOSQUITTO_USER=$MOSQUITTO_USER \
  --from-literal=MOSQUITTO_PASSWORD=$MOSQUITTO_PASSWORD \
  -n agricloud-edge-infra --dry-run=client -o yaml | kubectl apply -f -
ok "mosquitto-secret"

# ============================================================
# EDGE — Microservicios
# ============================================================

log "Edge — TimescaleDB credentials..."
kubectl create secret generic edge-db-credentials \
  --from-literal=DB_USER=$TIMESCALE_EDGE_USER \
  --from-literal=DB_PASSWORD=$TIMESCALE_EDGE_PASSWORD \
  -n agricloud-edge --dry-run=client -o yaml | kubectl apply -f -
ok "edge-db-credentials"

log "Edge — EMQX credentials..."
kubectl create secret generic edge-emqx-credentials \
  --from-literal=MQTT_CLOUD_USERNAME=$EMQX_CLOUD_USER \
  --from-literal=MQTT_CLOUD_PASSWORD=$EMQX_CLOUD_PASSWORD \
  -n agricloud-edge --dry-run=client -o yaml | kubectl apply -f -
ok "edge-emqx-credentials"

log "Edge — Mosquitto credentials..."
kubectl create secret generic edge-mosquitto-credentials \
  --from-literal=MQTT_LOCAL_USERNAME=$MOSQUITTO_USER \
  --from-literal=MQTT_LOCAL_PASSWORD=$MOSQUITTO_PASSWORD \
  -n agricloud-edge --dry-run=client -o yaml | kubectl apply -f -
ok "edge-mosquitto-credentials"

echo ""
echo "======================================================"
echo -e "${GREEN}✔ Todos los secrets aplicados correctamente${NC}"
echo "======================================================"