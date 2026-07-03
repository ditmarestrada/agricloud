package es.upv.ditmar.agricloud.edge.ai.accumulator;

import es.upv.ditmar.agricloud.edge.ai.model.TipoSensor;
import org.springframework.stereotype.Component;

import java.util.concurrent.ConcurrentHashMap;

@Component
public class ParcelaAccumulator {

    public record ParcelaKey(String tenantId, String parcelaId) {}

    // Map<ParcelaKey, Map<TipoSensor, SensorAccumulator>>
    private final ConcurrentHashMap<ParcelaKey, ConcurrentHashMap<TipoSensor, SensorAccumulator>>
            data = new ConcurrentHashMap<>();

    public void add(String tenantId, String parcelaId, TipoSensor tipoSensor, double valor) {
        ParcelaKey key = new ParcelaKey(tenantId, parcelaId);
        data.computeIfAbsent(key, k -> new ConcurrentHashMap<>())
                .computeIfAbsent(tipoSensor, k -> new SensorAccumulator())
                .add(valor);
    }

    public SensorAccumulator get(String tenantId, String parcelaId, TipoSensor tipoSensor) {
        ConcurrentHashMap<TipoSensor, SensorAccumulator> parcelaMap =
                data.get(new ParcelaKey(tenantId, parcelaId));
        if (parcelaMap == null) return null;
        return parcelaMap.get(tipoSensor);
    }

    public ConcurrentHashMap<ParcelaKey, ConcurrentHashMap<TipoSensor, SensorAccumulator>> getAll() {
        return data;
    }

    public void reset(String tenantId, String parcelaId, TipoSensor tipoSensor) {
        ConcurrentHashMap<TipoSensor, SensorAccumulator> parcelaMap =
                data.get(new ParcelaKey(tenantId, parcelaId));
        if (parcelaMap != null) {
            SensorAccumulator acc = parcelaMap.get(tipoSensor);
            if (acc != null) acc.reset();
        }
    }
}