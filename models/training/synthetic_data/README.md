# Datos Sintéticos de Entrenamiento

Datos generados sintéticamente para representar condiciones típicas
de cultivos españoles (hortalizas, frutales, viñedo).

## Variables simuladas
- Humedad del suelo: ciclos diarios con variación estacional
- Temperatura: ciclo día/noche con variación mensual (clima mediterráneo)
- Hora del día: distribución uniforme
- Tendencia de humedad: derivada de series temporales simuladas

## Etiquetado
Las etiquetas (regar/no regar) se generan con reglas agronomicas básicas:
- Regar si humedad_suelo < 40% Y temperatura > 20°C Y hora entre 6-10 o 18-21
