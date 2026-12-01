package com.voltgrid.station.application.load;

import com.voltgrid.station.domain.load.DynamicLoadControlMode;
import com.voltgrid.station.domain.load.SiteImportLimit;
import com.voltgrid.station.domain.load.StaticLoadAllocation;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * ENR-01 static load allocation foundation.
 * {@link DynamicLoadControlMode#DISABLED} — no live remote profile dispatch.
 */
@Service
public class LoadManagementService {

    public static final DynamicLoadControlMode DYNAMIC_MODE = DynamicLoadControlMode.DISABLED;

    private final LoadManagementStore store;
    private final Clock clock;

    public LoadManagementService(LoadManagementStore store, Clock clock) {
        this.store = store;
        this.clock = clock;
    }

    public DynamicLoadControlMode dynamicMode() {
        return DYNAMIC_MODE;
    }

    public SiteImportLimit publishImportLimit(
            String organizationId,
            String siteId,
            int limitAmps,
            int phaseCount,
            String source,
            String approvedBy,
            Instant effectiveFrom
    ) {
        requireNonBlank(organizationId, "organizationId");
        requireNonBlank(siteId, "siteId");
        requireNonBlank(source, "source");
        requireNonBlank(approvedBy, "approvedBy");
        Objects.requireNonNull(effectiveFrom, "effectiveFrom");
        if (limitAmps <= 0) {
            throw new IllegalArgumentException("limitAmps must be > 0");
        }

        int nextVersion = store.findActiveLimit(siteId).map(l -> l.version() + 1).orElse(1);
        Instant now = clock.instant();
        store.findActiveLimit(siteId).ifPresent(active -> store.saveLimit(new SiteImportLimit(
                active.id(), active.organizationId(), active.siteId(), active.version(),
                active.limitAmps(), active.phaseCount(), active.source(), active.approvedBy(),
                active.effectiveFrom(), now, "SUPERSEDED", active.createdAt()
        )));

        return store.saveLimit(new SiteImportLimit(
                "sil_" + UUID.randomUUID().toString().replace("-", ""),
                organizationId.trim(),
                siteId.trim(),
                nextVersion,
                limitAmps,
                phaseCount,
                source.trim(),
                approvedBy.trim(),
                effectiveFrom,
                null,
                "ACTIVE",
                now
        ));
    }

    public StaticLoadAllocation allocateStatic(
            String organizationId,
            String siteId,
            String stationId,
            int evseId,
            int allocatedAmps
    ) {
        requireNonBlank(organizationId, "organizationId");
        requireNonBlank(siteId, "siteId");
        requireNonBlank(stationId, "stationId");
        if (evseId <= 0 || allocatedAmps <= 0) {
            throw new IllegalArgumentException("evseId and allocatedAmps must be > 0");
        }

        SiteImportLimit limit = store.findActiveLimit(siteId)
                .filter(l -> l.covers(clock.instant()))
                .orElseThrow(() -> new IllegalArgumentException("No active import limit for site"));

        List<StaticLoadAllocation> existing = store.listAllocations(siteId, limit.id());
        int used = existing.stream().mapToInt(StaticLoadAllocation::allocatedAmps).sum();
        if (used + allocatedAmps > limit.limitAmps()) {
            throw new SiteImportLimitExceededException(
                    "Allocation " + allocatedAmps + "A would exceed site import limit "
                            + limit.limitAmps() + "A (used " + used + "A)"
            );
        }

        Instant now = clock.instant();
        return store.saveAllocation(new StaticLoadAllocation(
                "sla_" + UUID.randomUUID().toString().replace("-", ""),
                organizationId.trim(),
                siteId.trim(),
                limit.id(),
                stationId.trim(),
                evseId,
                allocatedAmps,
                now
        ));
    }

    /** Dynamic remote SetChargingProfile path — gated DISABLED. */
    public void dispatchDynamicProfile(String stationId, int evseId, int amps) {
        if (DYNAMIC_MODE == DynamicLoadControlMode.DISABLED) {
            throw new IllegalStateException(
                    "Dynamic load control is DISABLED; static allocation only; local safety overrides remote"
            );
        }
        throw new UnsupportedOperationException("dynamic dispatch not implemented");
    }

    public int remainingAmps(String siteId) {
        SiteImportLimit limit = store.findActiveLimit(siteId)
                .orElseThrow(() -> new IllegalArgumentException("No active import limit for site"));
        int used = store.listAllocations(siteId, limit.id()).stream()
                .mapToInt(StaticLoadAllocation::allocatedAmps)
                .sum();
        return Math.max(0, limit.limitAmps() - used);
    }

    private static void requireNonBlank(String value, String name) {
        Objects.requireNonNull(value, name);
        if (value.isBlank()) {
            throw new IllegalArgumentException(name + " must not be blank");
        }
    }
}
