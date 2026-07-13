#!/bin/bash
# Despliega un microservicio concreto
# Uso: ./scripts/deploy.sh <servicio> <entorno>
# Ejemplo: ./scripts/deploy.sh auth-service cloud
# Ejemplo: ./scripts/deploy.sh edge-ingestion edge

#!/bin/bash
# Cargar variables de entorno
if [ -f .env ]; then
  source .env
fi

GITHUB_USER="${GITHUB_USER:-tu-usuario-github}"
SERVICE=$1
ENTORNO=$2

if [ -z "$SERVICE" ] || [ -z "$ENTORNO" ]; then
  echo "Uso: ./scripts/deploy.sh <servicio> <entorno>"
  echo "Entorno: cloud | edge | simulators"
  exit 1
fi

case $ENTORNO in
  cloud)      SRC_PATH="services/cloud/$SERVICE" ;;
  edge)       SRC_PATH="services/edge/$SERVICE" ;;
  simulators) SRC_PATH="simulators/$SERVICE" ;;
  *)          echo "Entorno no válido: cloud | edge | simulators"; exit 1 ;;
esac

IMAGE="ghcr.io/$GITHUB_USER/agricloud/$SERVICE:latest"
NAMESPACE="agricloud"
[ "$ENTORNO" = "edge" ] && NAMESPACE="agricloud-edge"

echo "▶ Building $SERVICE..."
docker build -t $IMAGE ./$SRC_PATH

echo "▶ Pushing $IMAGE..."
docker push $IMAGE

echo "▶ Restarting deployment in K3s ($NAMESPACE)..."
kubectl rollout restart deployment/$SERVICE -n $NAMESPACE

echo "✔ $SERVICE desplegado correctamente"
