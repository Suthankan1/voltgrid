package com.voltgrid.station.domain.host;

import java.time.Instant;
import java.util.Objects;

public record SiteHostAssignment(
        String id,
        String organizationId,
        String siteId,
        String userId,
        SiteHostAssignmentStatus status,
        Instant assignedAt,
        Instant revokedAt,
        String assignedBy,
        Instant createdAt,
        Instant updatedAt
) {
    public SiteHostAssignment {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(organizationId, "organizationId");
        Objects.requireNonNull(siteId, "siteId");
        Objects.requireNonNull(userId, "userId");
        Objects.requireNonNull(status, "status");
        Objects.requireNonNull(assignedAt, "assignedAt");
        Objects.requireNonNull(assignedBy, "assignedBy");
        Objects.requireNonNull(createdAt, "createdAt");
        Objects.requireNonNull(updatedAt, "updatedAt");
        if (status == SiteHostAssignmentStatus.REVOKED && revokedAt == null) {
            throw new IllegalArgumentException("revokedAt required when status is REVOKED");
        }
        if (status == SiteHostAssignmentStatus.ACTIVE && revokedAt != null) {
            throw new IllegalArgumentException("revokedAt must be null when status is ACTIVE");
        }
    }

    public boolean isActive() {
        return status == SiteHostAssignmentStatus.ACTIVE;
    }
}
