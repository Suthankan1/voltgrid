package com.voltgrid.station.infrastructure.persistence.jpa;

import com.voltgrid.station.application.load.SolarBessStore;
import com.voltgrid.station.domain.load.SiteSolarBessSnapshot;
import com.voltgrid.station.domain.load.SolarBessOptimizationPlan;
import com.voltgrid.station.domain.load.SolarBessPlanStatus;
import com.voltgrid.station.domain.load.TelemetryFreshness;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Durable ENR-03 solar/BESS store on Flyway V48 snapshot/plan tables.
 * Live inverter dispatch remains {@code SolarBessDispatchMode.DISABLED}.
 */
@Component
public class JpaSolarBessStore implements SolarBessStore {

    private static final Set<String> ACTIVE_STATUSES = Set.of(
            SolarBessPlanStatus.OPTIMIZED_SHADOW.name(),
            SolarBessPlanStatus.SAFE_FALLBACK.name(),
            SolarBessPlanStatus.DRAFT.name()
    );

    private final SiteSolarBessSnapshotJpaRepository snapshotRepository;
    private final SolarBessOptimizationPlanJpaRepository planRepository;

    public JpaSolarBessStore(
            SiteSolarBessSnapshotJpaRepository snapshotRepository,
            SolarBessOptimizationPlanJpaRepository planRepository
    ) {
        this.snapshotRepository = snapshotRepository;
        this.planRepository = planRepository;
    }

    @Override
    @Transactional
    public SiteSolarBessSnapshot saveSnapshot(SiteSolarBessSnapshot snapshot) {
        return toSnapshot(snapshotRepository.saveAndFlush(fromSnapshot(snapshot)));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<SiteSolarBessSnapshot> findSnapshot(String id) {
        return snapshotRepository.findById(id).map(JpaSolarBessStore::toSnapshot);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<SiteSolarBessSnapshot> findLatestSnapshot(String siteId) {
        return snapshotRepository.findFirstBySiteIdOrderByObservedAtDescCreatedAtDesc(siteId)
                .map(JpaSolarBessStore::toSnapshot);
    }

    @Override
    @Transactional
    public SolarBessOptimizationPlan savePlan(SolarBessOptimizationPlan plan) {
        Optional<SolarBessOptimizationPlanEntity> existing = planRepository.findById(plan.id());
        if (existing.isPresent()) {
            SolarBessOptimizationPlanEntity entity = existing.get();
            entity.replaceMutableState(
                    plan.status().name(),
                    plan.targetBatteryPowerWatts(),
                    plan.expectedGridImportWatts(),
                    plan.respectsBatteryBounds(),
                    plan.respectsInverterLimits(),
                    plan.respectsGridImportCap(),
                    plan.liveDispatchAuthorized(),
                    plan.rationale(),
                    plan.version(),
                    plan.updatedAt()
            );
            return toPlan(planRepository.saveAndFlush(entity));
        }
        return toPlan(planRepository.saveAndFlush(fromPlan(plan)));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<SolarBessOptimizationPlan> findPlan(String id) {
        return planRepository.findById(id).map(JpaSolarBessStore::toPlan);
    }

    @Override
    @Transactional(readOnly = true)
    public List<SolarBessOptimizationPlan> listActivePlans(String siteId) {
        return planRepository.findBySiteIdAndStatusInOrderByCreatedAtAsc(siteId, ACTIVE_STATUSES).stream()
                .map(JpaSolarBessStore::toPlan)
                .toList();
    }

    private static SiteSolarBessSnapshot toSnapshot(SiteSolarBessSnapshotEntity entity) {
        return new SiteSolarBessSnapshot(
                entity.getId(),
                entity.getOrganizationId(),
                entity.getSiteId(),
                entity.getObservedAt(),
                entity.getMeterImportWatts(),
                entity.getPvGenerationWatts(),
                entity.getBatteryPowerWatts(),
                entity.getBatterySocPercent(),
                entity.getBatteryMinSocPercent(),
                entity.getBatteryMaxSocPercent(),
                entity.getInverterMaxChargeWatts(),
                entity.getInverterMaxDischargeWatts(),
                entity.getGridImportCapWatts(),
                TelemetryFreshness.valueOf(entity.getMeterFreshness()),
                TelemetryFreshness.valueOf(entity.getPvFreshness()),
                TelemetryFreshness.valueOf(entity.getBatteryFreshness()),
                entity.isSafeFallbackActive(),
                entity.getNote(),
                entity.getCreatedAt()
        );
    }

    private static SiteSolarBessSnapshotEntity fromSnapshot(SiteSolarBessSnapshot snapshot) {
        return new SiteSolarBessSnapshotEntity(
                snapshot.id(),
                snapshot.organizationId(),
                snapshot.siteId(),
                snapshot.observedAt(),
                snapshot.meterImportWatts(),
                snapshot.pvGenerationWatts(),
                snapshot.batteryPowerWatts(),
                snapshot.batterySocPercent(),
                snapshot.batteryMinSocPercent() != null ? snapshot.batteryMinSocPercent() : 10,
                snapshot.batteryMaxSocPercent() != null ? snapshot.batteryMaxSocPercent() : 90,
                snapshot.inverterMaxChargeWatts(),
                snapshot.inverterMaxDischargeWatts(),
                snapshot.gridImportCapWatts(),
                snapshot.meterFreshness().name(),
                snapshot.pvFreshness().name(),
                snapshot.batteryFreshness().name(),
                snapshot.safeFallbackActive(),
                snapshot.note(),
                snapshot.createdAt()
        );
    }

    private static SolarBessOptimizationPlan toPlan(SolarBessOptimizationPlanEntity entity) {
        return new SolarBessOptimizationPlan(
                entity.getId(),
                entity.getOrganizationId(),
                entity.getSiteId(),
                entity.getSnapshotId(),
                SolarBessPlanStatus.valueOf(entity.getStatus()),
                entity.getTargetBatteryPowerWatts(),
                entity.getExpectedGridImportWatts(),
                entity.isRespectsBatteryBounds(),
                entity.isRespectsInverterLimits(),
                entity.isRespectsGridImportCap(),
                entity.isLiveDispatchAuthorized(),
                entity.getRationale(),
                entity.getVersion(),
                entity.getCreatedAt(),
                entity.getUpdatedAt()
        );
    }

    private static SolarBessOptimizationPlanEntity fromPlan(SolarBessOptimizationPlan plan) {
        return new SolarBessOptimizationPlanEntity(
                plan.id(),
                plan.organizationId(),
                plan.siteId(),
                plan.snapshotId(),
                plan.status().name(),
                plan.targetBatteryPowerWatts(),
                plan.expectedGridImportWatts(),
                plan.respectsBatteryBounds(),
                plan.respectsInverterLimits(),
                plan.respectsGridImportCap(),
                plan.liveDispatchAuthorized(),
                plan.rationale(),
                plan.version(),
                plan.createdAt(),
                plan.updatedAt()
        );
    }
}
