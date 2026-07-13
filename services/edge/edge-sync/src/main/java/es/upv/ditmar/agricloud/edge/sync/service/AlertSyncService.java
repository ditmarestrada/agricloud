package es.upv.ditmar.agricloud.edge.sync.service;


import es.upv.ditmar.agricloud.edge.sync.repository.EdgeAlertRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class AlertSyncService {

    private final EdgeAlertRepository edgeAlertRepository;
    
    @Transactional
    public void markAsSynced(List<String> ids) {
        edgeAlertRepository.markAsSynced(ids);
    }
}
