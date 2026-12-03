package com.voltgrid.operations.infrastructure.persistence.maintenance;

import com.voltgrid.operations.application.CollectionPosition;
import com.voltgrid.operations.application.maintenance.AnomalyAlertStore;
import com.voltgrid.operations.domain.maintenance.AnomalyAlertMode;
import com.voltgrid.operations.domain.maintenance.AnomalyReviewStatus;
import com.voltgrid.operations.domain.maintenance.AnomalySeverity;
import com.voltgrid.operations.domain.maintenance.MaintenanceAnomalyAlert;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

/**
 * Durable OPS-06 anomaly alert store on Flyway V12 {@code maintenance_anomaly_alerts}.
 * Automated shutdown remains DISABLED at {@code PredictiveMaintenanceService}.
 */
@Component
public class JpaAnomalyAlertStore implements AnomalyAlertStore {

    private final MaintenanceAnomalyAlertJpaRepository alerts;

    public JpaAnomalyAlertStore(MaintenanceAnomalyAlertJpaRepository alerts) {
        this.alerts = alerts;
    }

    @Override
    @Transactional
    public MaintenanceAnomalyAlert save(MaintenanceAnomalyAlert alert) {
        Optional<MaintenanceAnomalyAlertEntity> existing = alerts.findById(alert.id());
        if (existing.isPresent()) {
            MaintenanceAnomalyAlertEntity entity = existing.get();
            entity.replaceReviewState(alert.reviewStatus().name(), alert.reviewedAt());
            return toDomain(alerts.saveAndFlush(entity));
        }
        return toDomain(alerts.saveAndFlush(fromDomain(alert)));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<MaintenanceAnomalyAlert> findById(String id) {
        return alerts.findById(id).map(JpaAnomalyAlertStore::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public List<MaintenanceAnomalyAlert> listPage(String organizationId, CollectionPosition after, int limit) {
        var rows = after == null
                ? alerts.findByOrganizationIdOrderByCreatedAtAscIdAsc(organizationId, Limit.of(limit))
                : alerts.findPageAfter(organizationId, after.timestamp(), after.id(), limit);
        return rows.stream()
                .map(JpaAnomalyAlertStore::toDomain)
                .toList();
    }

    private static MaintenanceAnomalyAlert toDomain(MaintenanceAnomalyAlertEntity entity) {
        return new MaintenanceAnomalyAlert(
                entity.getId(),
                entity.getOrganizationId(),
                entity.getStationId(),
                entity.getEvseId(),
                entity.getRuleCode(),
                AnomalySeverity.valueOf(entity.getSeverity()),
                entity.getEvidence(),
                entity.getSampleSize(),
                AnomalyAlertMode.valueOf(entity.getMode()),
                AnomalyReviewStatus.valueOf(entity.getReviewStatus()),
                entity.getCreatedAt(),
                entity.getReviewedAt()
        );
    }

    private static MaintenanceAnomalyAlertEntity fromDomain(MaintenanceAnomalyAlert alert) {
        return new MaintenanceAnomalyAlertEntity(
                alert.id(),
                alert.organizationId(),
                alert.stationId(),
                alert.evseId(),
                alert.ruleCode(),
                alert.severity().name(),
                alert.evidence(),
                alert.sampleSize(),
                alert.mode().name(),
                alert.reviewStatus().name(),
                alert.createdAt(),
                alert.reviewedAt()
        );
    }
}
