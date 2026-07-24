#!/bin/bash
# zip-sources.sh — Zipea los src/main de todos los servicios

OUTPUT_DIR="$HOME/Downloads/agricloud-sources"
mkdir -p "$OUTPUT_DIR"

# Servicios cloud
CLOUD_SERVICES=(
  "auth-service"
  "farm-service"
  "device-service"
  "telemetry-service"
  "alert-service"
  "ai-model-service"
  "api-gateway"
)

# Servicios edge
EDGE_SERVICES=(
  "edge-ingestion"
  "edge-ai"
  "edge-sync"
)

# Simuladores
SIMULATORS=(
  "field-sensor-simulator"
  "field-actuator-simulator"
)

echo "▶ Zipeando servicios cloud..."
for SERVICE in "${CLOUD_SERVICES[@]}"; do
  SRC="services/cloud/$SERVICE/src/main"
  if [ -d "$SRC" ]; then
    zip -rq "$OUTPUT_DIR/$SERVICE.zip" "$SRC"
    echo "✔ $SERVICE.zip"
  else
    echo "⚠ No encontrado: $SRC"
  fi
done

echo "▶ Zipeando servicios edge..."
for SERVICE in "${EDGE_SERVICES[@]}"; do
  SRC="services/edge/$SERVICE/src/main"
  if [ -d "$SRC" ]; then
    zip -rq "$OUTPUT_DIR/$SERVICE.zip" "$SRC"
    echo "✔ $SERVICE.zip"
  else
    echo "⚠ No encontrado: $SRC"
  fi
done

echo "▶ Zipeando simuladores..."
for SERVICE in "${SIMULATORS[@]}"; do
  SRC="simulators/$SERVICE/src/main"
  if [ -d "$SRC" ]; then
    zip -rq "$OUTPUT_DIR/$SERVICE.zip" "$SRC"
    echo "✔ $SERVICE.zip"
  else
    echo "⚠ No encontrado: $SRC"
  fi
done

# Zipear todo junto
echo "▶ Creando zip final..."
cd "$HOME/Downloads"
zip -rq "agricloud-sources.zip" "agricloud-sources/"
echo "✔ agricloud-sources.zip creado en $HOME/Downloads"
echo "======================================"
echo "✔ Listo — $OUTPUT_DIR"