package es.upv.ditmar.agricloud.edge.sync.service;

import es.upv.ditmar.agricloud.edge.sync.model.DailySummary;
import es.upv.ditmar.agricloud.edge.sync.model.SyncEstado;
import es.upv.ditmar.agricloud.edge.sync.repository.DailySummaryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class DailySummaryService {

    private final DailySummaryRepository dailySummaryRepository;

    @Transactional
    public void markAsSynced(List<String> ids) {
        dailySummaryRepository.markAsSynced(ids);
    }

    @Transactional(readOnly = true)
    public List<DailySummary> findBySyncEstadoOrderByDayStartAsc(SyncEstado syncEstado) {
        return dailySummaryRepository
                .findBySyncEstadoOrderByDayStartAsc(syncEstado);
    }
}
