package com.voltgrid.operations.application.maintenance;

import com.voltgrid.operations.application.CollectionPosition;
import com.voltgrid.operations.application.OperationsCollectionBounds;
import com.voltgrid.operations.domain.maintenance.MaintenanceAnomalyAlert;

import java.util.List;
import java.util.Optional;

public interface AnomalyAlertStore {

    MaintenanceAnomalyAlert save(MaintenanceAnomalyAlert alert);

    Optional<MaintenanceAnomalyAlert> findById(String id);

    default List<MaintenanceAnomalyAlert> listByOrganization(String organizationId) {
        return listPage(organizationId, null, OperationsCollectionBounds.MAX_LIST_ROWS);
    }

    List<MaintenanceAnomalyAlert> listPage(String organizationId, CollectionPosition after, int limit);
}
