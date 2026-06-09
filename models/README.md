# Modelos de IA — AgriCloud

## Modelo activo
- `irrigation-v1.tflite` — modelo inicial de decisión de riego
- Entrenado con datos sintéticos representativos de cultivos españoles típicos

## Entradas del modelo
| Variable | Tipo | Rango |
|---|---|---|
| humedad_suelo | float | 0.0 - 100.0 (%) |
| temperatura | float | -10.0 - 50.0 (°C) |
| hora_dia | float | 0.0 - 23.0 |
| tendencia_humedad | float | -1.0 (bajando) / 0.0 (estable) / 1.0 (subiendo) |

## Salida del modelo
| Variable | Tipo | Descripción |
|---|---|---|
| regar | boolean | true = activar riego |
| duracion_minutos | int | duración estimada del riego |

## Reentrenamiento
Ver `training/train_model.py` para reentrenar con nuevos datos.
El pipeline de reentrenamiento automático queda propuesto como trabajo futuro.
