#!/usr/bin/env bash
# test-netpol-support.sh
# Verifica si tu instalación de Rancher Desktop (K3s) aplica NetworkPolicy.
# Crea 2 pods desechables en el namespace 'default', aplica un deny-all
# de ingress, y comprueba si el tráfico realmente se bloquea.
# No toca nada de agricloud-* — es 100% aislado y se autolimpia al final.

set -e

echo ">> Creando pods de prueba (test-a, test-b)..."
kubectl run test-a --image=nginx:alpine --restart=Never >/dev/null
kubectl run test-b --image=busybox:1.36 --restart=Never -- sleep 3600 >/dev/null

echo ">> Esperando a que estén Running..."
kubectl wait --for=condition=Ready pod/test-a --timeout=60s >/dev/null
kubectl wait --for=condition=Ready pod/test-b --timeout=60s >/dev/null

IP_A=$(kubectl get pod test-a -o jsonpath='{.status.podIP}')
echo ">> IP de test-a: $IP_A"

echo ">> Probando conectividad SIN policy (debe funcionar)..."
if kubectl exec test-b -- wget -q -T 3 -O- "http://${IP_A}" >/dev/null 2>&1; then
  echo "   OK: test-b alcanza a test-a (esperado)"
else
  echo "   ADVERTENCIA: no hay conectividad ni siquiera sin policy. Revisa la red del cluster antes de continuar."
fi

echo ">> Aplicando NetworkPolicy deny-all-ingress en namespace default..."
kubectl apply -f - <<EOF >/dev/null
apiVersion: networking.k8s.io/v1
kind: NetworkPolicy
metadata:
  name: deny-all-ingress-test
  namespace: default
spec:
  podSelector: {}
  policyTypes:
    - Ingress
EOF

sleep 3

echo ">> Probando conectividad CON policy (debe FALLAR si tu CNI soporta NetworkPolicy)..."
if kubectl exec test-b -- wget -q -T 3 -O- "http://${IP_A}" >/dev/null 2>&1; then
  echo ""
  echo "   RESULTADO: la conexión SIGUIÓ funcionando."
  echo "   => Tu Rancher Desktop NO está aplicando NetworkPolicy."
  echo "   => Usa el plan B: escalar el namespace 'agricloud' a 0 réplicas."
else
  echo ""
  echo "   RESULTADO: la conexión fue bloqueada."
  echo "   => Tu Rancher Desktop SÍ aplica NetworkPolicy correctamente."
  echo "   => Puedes seguir con el manifiesto deny-cloud-egress.yaml sin problema."
fi

echo ""
echo ">> Limpiando recursos de prueba..."
kubectl delete pod test-a test-b --ignore-not-found >/dev/null
kubectl delete networkpolicy deny-all-ingress-test -n default --ignore-not-found >/dev/null
echo ">> Listo."
