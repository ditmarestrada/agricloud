#!/bin/bash
# Instala K3s en Oracle Cloud — ejecutar UNA SOLA VEZ en la instancia ARM
# Prerrequisito: ssh ubuntu@<ORACLE_IP>

echo "▶ Instalando K3s..."
curl -sfL https://get.k3s.io | sh -

echo "▶ Copiando kubeconfig..."
mkdir -p ~/.kube
sudo cp /etc/rancher/k3s/k3s.yaml ~/.kube/config
sudo chown $(id -u):$(id -g) ~/.kube/config

echo "▶ Verificando..."
kubectl get nodes

echo "✔ K3s instalado. Copia el kubeconfig a tu máquina local."
echo "  sudo cat /etc/rancher/k3s/k3s.yaml"
