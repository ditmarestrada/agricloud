#!/bin/bash
# Construye y publica TODAS las imágenes sin desplegar
GITHUB_USER="${GITHUB_USER:-tu-usuario-github}"

CLOUD="auth-service farm-service device-service telemetry-service alert-service ai-model-service api-gateway"
EDGE="edge-ingestion edge-ai edge-sync"
SIMS="field-sensor-simulator field-actuator-simulator"

for s in $CLOUD; do
  echo "▶ Building cloud/$s..."
  docker build -t ghcr.io/$GITHUB_USER/agricloud/$s:latest ./services/cloud/$s
  docker push ghcr.io/$GITHUB_USER/agricloud/$s:latest
done

for s in $EDGE; do
  echo "▶ Building edge/$s..."
  docker build -t ghcr.io/$GITHUB_USER/agricloud/$s:latest ./services/edge/$s
  docker push ghcr.io/$GITHUB_USER/agricloud/$s:latest
done

for s in $SIMS; do
  echo "▶ Building simulator/$s..."
  docker build -t ghcr.io/$GITHUB_USER/agricloud/$s:latest ./simulators/$s
  docker push ghcr.io/$GITHUB_USER/agricloud/$s:latest
done

docker build -t ghcr.io/$GITHUB_USER/agricloud/frontend:latest ./frontend
docker push ghcr.io/$GITHUB_USER/agricloud/frontend:latest

echo "✔ Todas las imágenes publicadas"
