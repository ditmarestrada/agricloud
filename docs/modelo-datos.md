# Modelo de Datos

## Jerarquía de entidades

```
Agricultor (Tenant)
  └── Finca (1..N)
       ├── Nombre, descripción, ubicación
       ├── Polígono geoespacial (GeoJSON)
       └── Parcela (1..N por finca)
            ├── Nombre, tipo de cultivo
            ├── Polígono geoespacial (GeoJSON)
            └── Dispositivo (1..N por parcela)
                 ├── Tipo: sensor | actuador
                 ├── Subtipo: humedad_suelo | temperatura |
                 │   humedad_aire | lluvia | valvula | bomba
                 ├── Coordenadas GPS (punto en mapa)
                 ├── Estado: activo | inactivo | fallo
                 └── Umbrales de alerta configurables
```

## Aislamiento multi-tenant

Cada entidad contiene `tenant_id`. Todos los repositorios filtran automáticamente por el tenant del JWT.
