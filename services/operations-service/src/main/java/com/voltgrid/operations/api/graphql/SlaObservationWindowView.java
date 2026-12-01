package com.voltgrid.operations.api.graphql;

import com.voltgrid.operations.domain.sla.SlaObservationWindow;

public record SlaObservationWindowView(
        String id,
        String organizationId,
        String scopeType,
        String scopeId,
        String windowStart,
        String windowEnd,
        String timezone,
        String createdAt
) {
    public static SlaObservationWindowView from(SlaObservationWindow window) {
        return new SlaObservationWindowView(
                window.id(),
                window.organizationId(),
                window.scopeType().name(),
                window.scopeId(),
                window.windowStart().toString(),
                window.windowEnd().toString(),
                window.timezone(),
                window.createdAt().toString()
        );
    }
}
