# Tópicos MQTT

## Campo → Edge (Mosquitto local)
```
/field/{tenantId}/{fincaId}/{parcelaId}/sensor/soil_moisture
/field/{tenantId}/{fincaId}/{parcelaId}/sensor/temperature
/field/{tenantId}/{fincaId}/{parcelaId}/sensor/humidity_air
/field/{tenantId}/{fincaId}/{parcelaId}/sensor/rainfall
```

## Edge → Actuadores
```
/field/{tenantId}/{fincaId}/{parcelaId}/actuator/{deviceId}/command
/field/{tenantId}/{fincaId}/{parcelaId}/actuator/{deviceId}/confirm
/field/{tenantId}/{fincaId}/{parcelaId}/actuator/{deviceId}/status
```

## Edge → Cloud (EMQX)
```
/edge/{tenantId}/alerts/critical       ← tiempo real
/edge/{tenantId}/aggregates/hourly     ← cada hora
/edge/{tenantId}/summary/daily         ← cada día
```

## Cloud → Edge (OTA modelos)
```
/cloud/{tenantId}/model/update
/cloud/{tenantId}/model/deploy
```
