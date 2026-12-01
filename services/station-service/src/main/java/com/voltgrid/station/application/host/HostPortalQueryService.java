package com.voltgrid.station.application.host;

import com.voltgrid.station.domain.StationStatus;
import com.voltgrid.station.domain.host.HostFinanceViewMode;
import com.voltgrid.station.domain.host.HostPortalPilotMode;
import com.voltgrid.station.domain.host.HostSiteOperationalSnapshot;
import com.voltgrid.station.domain.host.HostSiteOperationalSnapshot.ObservationFreshness;
import com.voltgrid.station.domain.host.SiteHostAssignment;
import com.voltgrid.station.infrastructure.persistence.jpa.ChargingStationEntity;
import com.voltgrid.station.infrastructure.persistence.jpa.ChargingStationJpaRepository;
import com.voltgrid.station.infrastructure.persistence.jpa.SiteEntity;
import com.voltgrid.station.infrastructure.persistence.jpa.SiteJpaRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;

/**
 * HOST-01 read-only host portal pilot.
 * Finance views stay DISABLED; no invented revenue or uptime percentages.
 * Catalog/observation ports are backed by Site + ChargingStation persistence.
 */
@Service
public class HostPortalQueryService {

    public static final HostFinanceViewMode FINANCE_VIEW_MODE = HostFinanceViewMode.DISABLED;
    public static final HostPortalPilotMode PILOT_MODE = HostPortalPilotMode.READ_ONLY_OPERATIONS;
    public static final Duration STALE_AFTER = Duration.ofMinutes(15);

    private final SiteHostAssignmentService assignments;
    private final Function<String, SiteCatalogEntry> siteCatalog;
    private final Function<String, List<StationObservation>> stationObservations;
    private final Clock clock;

    @Autowired
    public HostPortalQueryService(
            SiteHostAssignmentService assignments,
            SiteJpaRepository siteRepository,
            ChargingStationJpaRepository stationRepository,
            Clock clock
    ) {
        this(
                assignments,
                siteId -> siteRepository.findById(siteId)
                        .map(HostPortalQueryService::toCatalogEntry)
                        .orElse(null),
                siteId -> stationRepository.findBySiteIdOrderByIdAsc(siteId).stream()
                        .map(HostPortalQueryService::toObservation)
                        .toList(),
                clock
        );
    }

    public HostPortalQueryService(
            SiteHostAssignmentService assignments,
            Function<String, SiteCatalogEntry> siteCatalog,
            Function<String, List<StationObservation>> stationObservations,
            Clock clock
    ) {
        this.assignments = assignments;
        this.siteCatalog = siteCatalog;
        this.stationObservations = stationObservations;
        this.clock = clock;
    }

    /** Test/helper constructor with empty catalog/observation ports. */
    public HostPortalQueryService(SiteHostAssignmentService assignments, Clock clock) {
        this(assignments, id -> null, id -> List.of(), clock);
    }

    public HostFinanceViewMode financeViewMode() {
        return FINANCE_VIEW_MODE;
    }

    public HostPortalPilotMode pilotMode() {
        return PILOT_MODE;
    }

    @Transactional(readOnly = true)
    public List<HostSiteOperationalSnapshot> listOwnedSites(String organizationId, String userId) {
        requireNonBlank(organizationId, "organizationId");
        requireNonBlank(userId, "userId");

        List<HostSiteOperationalSnapshot> snapshots = new ArrayList<>();
        for (SiteHostAssignment assignment : assignments.listActiveAssignments(organizationId, userId)) {
            snapshots.add(snapshotForAssignedSite(organizationId, assignment.siteId(), userId));
        }
        return snapshots;
    }

    @Transactional(readOnly = true)
    public HostSiteOperationalSnapshot getOwnedSite(String organizationId, String siteId, String userId) {
        requireNonBlank(organizationId, "organizationId");
        requireNonBlank(siteId, "siteId");
        requireNonBlank(userId, "userId");

        if (!assignments.isAssigned(organizationId, siteId, userId)) {
            throw new HostSiteAccessDeniedException(
                    "Site not assigned to host",
                    organizationId, siteId, userId
            );
        }
        return snapshotForAssignedSite(organizationId, siteId, userId);
    }

    /**
     * Finance/revenue/settlement remain gated until a separate authorized release.
     */
    @Transactional(readOnly = true)
    public Map<String, Object> getFinanceView(String organizationId, String siteId, String userId) {
        // Still enforce assignment so unauthorized hosts cannot probe the gate.
        getOwnedSite(organizationId, siteId, userId);
        if (FINANCE_VIEW_MODE == HostFinanceViewMode.DISABLED) {
            throw new HostFinanceDisabledException(FINANCE_VIEW_MODE);
        }
        throw new IllegalStateException("finance view mode must stay DISABLED in this foundation");
    }

    private HostSiteOperationalSnapshot snapshotForAssignedSite(
            String organizationId,
            String siteId,
            String userId
    ) {
        SiteCatalogEntry site = siteCatalog.apply(siteId);
        String siteName = site != null && site.name() != null && !site.name().isBlank()
                ? site.name()
                : siteId;

        if (site != null && site.organizationId() != null
                && !site.organizationId().equals(organizationId)) {
            throw new HostSiteAccessDeniedException(
                    "Site belongs to another organization",
                    organizationId, siteId, userId
            );
        }

        List<StationObservation> observations = stationObservations.apply(siteId);
        Instant now = clock.instant();

        if (observations == null || observations.isEmpty()) {
            return new HostSiteOperationalSnapshot(
                    organizationId,
                    siteId,
                    siteName,
                    0,
                    0,
                    ObservationFreshness.MISSING,
                    null,
                    "No station observations in window; uptime not claimed"
            );
        }

        Instant latest = null;
        int online = 0;
        for (StationObservation observation : observations) {
            if (observation.lastSeenAt() != null
                    && (latest == null || observation.lastSeenAt().isAfter(latest))) {
                latest = observation.lastSeenAt();
            }
            if (observation.online()) {
                online++;
            }
        }

        ObservationFreshness freshness;
        if (latest == null) {
            freshness = ObservationFreshness.MISSING;
        } else if (Duration.between(latest, now).compareTo(STALE_AFTER) > 0) {
            freshness = ObservationFreshness.STALE;
        } else {
            freshness = ObservationFreshness.FRESH;
        }

        return new HostSiteOperationalSnapshot(
                organizationId,
                siteId,
                siteName,
                observations.size(),
                online,
                freshness,
                latest,
                freshness == ObservationFreshness.FRESH
                        ? "Operational read-only pilot"
                        : "Observation window incomplete or stale; uptime not claimed"
        );
    }

    private static SiteCatalogEntry toCatalogEntry(SiteEntity site) {
        return new SiteCatalogEntry(site.getId(), site.getOrganizationId(), site.getName());
    }

    private static StationObservation toObservation(ChargingStationEntity station) {
        return new StationObservation(
                station.getId(),
                station.getStatus() == StationStatus.ONLINE,
                station.getLastSeenAt()
        );
    }

    private static void requireNonBlank(String value, String name) {
        Objects.requireNonNull(value, name);
        if (value.isBlank()) {
            throw new IllegalArgumentException(name + " must not be blank");
        }
    }

    public record SiteCatalogEntry(String siteId, String organizationId, String name) {}

    public record StationObservation(String stationId, boolean online, Instant lastSeenAt) {}
}
