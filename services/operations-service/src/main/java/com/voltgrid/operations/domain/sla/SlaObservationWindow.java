package com.voltgrid.operations.domain.sla;

import java.time.Instant;
import java.util.Objects;

public record SlaObservationWindow(
        String id,
        String organizationId,
        SlaScopeType scopeType,
        String scopeId,
        Instant windowStart,
        Instant windowEnd,
        String timezone,
        Instant createdAt
) {
    public SlaObservationWindow {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(organizationId, "organizationId");
        Objects.requireNonNull(scopeType, "scopeType");
        Objects.requireNonNull(windowStart, "windowStart");
        Objects.requireNonNull(windowEnd, "windowEnd");
        Objects.requireNonNull(timezone, "timezone");
        Objects.requireNonNull(createdAt, "createdAt");
        if (!windowEnd.isAfter(windowStart)) {
            throw new IllegalArgumentException("windowEnd must be after windowStart");
        }
        if (scopeType == SlaScopeType.TENANT) {
            if (scopeId != null) {
                throw new IllegalArgumentException("TENANT scope must not set scopeId");
            }
        } else if (scopeId == null || scopeId.isBlank()) {
            throw new IllegalArgumentException("scopeId required for " + scopeType);
        }
    }
}
