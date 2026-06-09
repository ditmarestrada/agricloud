#!/bin/bash
# Instala K3s en la máquina local para simular el entorno edge
# Ejecutar UNA SOLA VEZ

echo "▶ Instalando K3s en modo edge (local)..."
curl -sfL https://get.k3s.io | INSTALL_K3S_EXEC="--write-kubeconfig-mode 644" sh -

mkdir -p ~/.kube
sudo cp /etc/rancher/k3s/k3s.yaml ~/.kube/config-edge
export KUBECONFIG=~/.kube/config-edge

echo "▶ Verificando..."
kubectl get nodes

echo "✔ K3s edge instalado."
echo "  Para usarlo: export KUBECONFIG=~/.kube/config-edge"
