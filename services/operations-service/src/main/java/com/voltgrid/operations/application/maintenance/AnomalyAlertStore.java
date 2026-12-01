package com.voltgrid.operations.application.maintenance;

import com.voltgrid.operations.domain.maintenance.MaintenanceAnomalyAlert;

import java.util.List;
import java.util.Optional;

public interface AnomalyAlertStore {

    MaintenanceAnomalyAlert save(MaintenanceAnomalyAlert alert);

    Optional<MaintenanceAnomalyAlert> findById(String id);

    List<MaintenanceAnomalyAlert> listByOrganization(String organizationId);
}
