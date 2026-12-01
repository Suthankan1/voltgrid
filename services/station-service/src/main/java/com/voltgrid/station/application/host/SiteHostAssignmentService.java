package com.voltgrid.station.application.host;

import com.voltgrid.station.domain.host.SiteHostAssignment;
import com.voltgrid.station.domain.host.SiteHostAssignmentStatus;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * HOST-01 assignment lifecycle. Explicit site grants only — never all CPO sites by default.
 */
@Service
public class SiteHostAssignmentService {

    private final SiteHostAssignmentStore store;
    private final Clock clock;

    public SiteHostAssignmentService(SiteHostAssignmentStore store, Clock clock) {
        this.store = store;
        this.clock = clock;
    }

    public SiteHostAssignment assign(String organizationId, String siteId, String userId, String assignedBy) {
        requireNonBlank(organizationId, "organizationId");
        requireNonBlank(siteId, "siteId");
        requireNonBlank(userId, "userId");
        requireNonBlank(assignedBy, "assignedBy");

        Instant now = clock.instant();
        Optional<SiteHostAssignment> existing = store.findByOrgSiteUser(organizationId, siteId, userId.trim());
        if (existing.isPresent()) {
            SiteHostAssignment prior = existing.get();
            if (prior.isActive()) {
                return prior;
            }
            SiteHostAssignment reactivated = new SiteHostAssignment(
                    prior.id(),
                    prior.organizationId(),
                    prior.siteId(),
                    prior.userId(),
                    SiteHostAssignmentStatus.ACTIVE,
                    now,
                    null,
                    assignedBy.trim(),
                    prior.createdAt(),
                    now
            );
            return store.save(reactivated);
        }

        SiteHostAssignment created = new SiteHostAssignment(
                "sha_" + UUID.randomUUID().toString().replace("-", ""),
                organizationId.trim(),
                siteId.trim(),
                userId.trim(),
                SiteHostAssignmentStatus.ACTIVE,
                now,
                null,
                assignedBy.trim(),
                now,
                now
        );
        return store.save(created);
    }

    public SiteHostAssignment revoke(String organizationId, String siteId, String userId) {
        requireNonBlank(organizationId, "organizationId");
        requireNonBlank(siteId, "siteId");
        requireNonBlank(userId, "userId");

        SiteHostAssignment prior = store.findByOrgSiteUser(organizationId, siteId, userId.trim())
                .orElseThrow(() -> new HostSiteAccessDeniedException(
                        "No site-host assignment to revoke",
                        organizationId, siteId, userId
                ));
        if (!prior.isActive()) {
            return prior;
        }
        Instant now = clock.instant();
        SiteHostAssignment revoked = new SiteHostAssignment(
                prior.id(),
                prior.organizationId(),
                prior.siteId(),
                prior.userId(),
                SiteHostAssignmentStatus.REVOKED,
                prior.assignedAt(),
                now,
                prior.assignedBy(),
                prior.createdAt(),
                now
        );
        return store.save(revoked);
    }

    public boolean isAssigned(String organizationId, String siteId, String userId) {
        return store.findByOrgSiteUser(organizationId, siteId, userId)
                .filter(SiteHostAssignment::isActive)
                .isPresent();
    }

    public List<SiteHostAssignment> listActiveAssignments(String organizationId, String userId) {
        return store.listActiveByOrgUser(organizationId, userId);
    }

    private static void requireNonBlank(String value, String name) {
        Objects.requireNonNull(value, name);
        if (value.isBlank()) {
            throw new IllegalArgumentException(name + " must not be blank");
        }
    }
}
