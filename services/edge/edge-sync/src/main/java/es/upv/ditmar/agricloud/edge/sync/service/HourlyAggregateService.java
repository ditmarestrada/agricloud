package es.upv.ditmar.agricloud.edge.sync.service;

import es.upv.ditmar.agricloud.edge.sync.model.HourlyAggregate;
import es.upv.ditmar.agricloud.edge.sync.model.SyncEstado;
import es.upv.ditmar.agricloud.edge.sync.repository.HourlyAggregateRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class HourlyAggregateService {

    private final HourlyAggregateRepository hourlyAggregateRepository;

    @Transactional
    public void markAsSynced(List<String> ids) {
        hourlyAggregateRepository.markAsSynced(ids);
    }

    @Transactional(readOnly = true)
    public List<HourlyAggregate> findBySyncEstadoOrderByPeriodStartAsc(SyncEstado syncEstado) {
        return hourlyAggregateRepository
                .findBySyncEstadoOrderByPeriodStartAsc(syncEstado);
    }
}