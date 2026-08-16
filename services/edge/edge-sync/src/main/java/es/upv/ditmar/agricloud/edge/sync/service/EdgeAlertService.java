package es.upv.ditmar.agricloud.edge.sync.service;


import es.upv.ditmar.agricloud.edge.sync.model.EdgeAlert;
import es.upv.ditmar.agricloud.edge.sync.model.SyncEstado;
import es.upv.ditmar.agricloud.edge.sync.repository.EdgeAlertRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class EdgeAlertService {

    private final EdgeAlertRepository edgeAlertRepository;
    
    @Transactional
    public void markAsSynced(List<String> ids) {
        edgeAlertRepository.markAsSynced(ids);
    }

    @Transactional(readOnly = true)
    public List<EdgeAlert> findBySyncEstadoOrderByOccurredAtAsc(SyncEstado syncEstado) {
        return edgeAlertRepository
                .findBySyncEstadoOrderByOccurredAtAsc(syncEstado);
    }
}
