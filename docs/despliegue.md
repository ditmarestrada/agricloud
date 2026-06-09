# Guía de Despliegue

## Requisitos previos
- Cuenta Oracle Cloud Free Tier activa
- kubectl instalado en local
- Docker instalado en local
- Acceso a ghcr.io configurado

## 1. Instalar K3s en Oracle Cloud

```bash
chmod +x scripts/setup-oracle.sh
./scripts/setup-oracle.sh
```

## 2. Instalar K3s en local (edge)

```bash
chmod +x scripts/setup-edge.sh
./scripts/setup-edge.sh
```

## 3. Configurar secrets

Editar cada `secret.yaml` en `k8s/` con valores reales, aplicar con kubectl, luego vaciar los valores antes de commitear.

```bash
# Ejemplo para postgres
nano k8s/cloud/infra/postgres/secret.yaml
kubectl apply -f k8s/cloud/infra/postgres/secret.yaml
# Vaciar valores en el yaml antes de git commit
```

## 4. Desplegar infraestructura

```bash
kubectl apply -f k8s/cloud/namespace.yaml
kubectl apply -f k8s/cloud/rbac/
kubectl apply -f k8s/cloud/infra/postgres/
kubectl apply -f k8s/cloud/infra/timescaledb/
kubectl apply -f k8s/cloud/infra/rabbitmq/
kubectl apply -f k8s/cloud/infra/emqx/
kubectl apply -f k8s/cloud/infra/nginx/
```

## 5. Verificar pods

```bash
kubectl get pods -n agricloud-infra
```

## 6. Desplegar microservicios (uno a uno)

```bash
./scripts/deploy.sh auth-service cloud
./scripts/deploy.sh farm-service cloud
# ...
```
