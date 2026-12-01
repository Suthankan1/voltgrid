package com.voltgrid.station.domain.accessibility;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;

public record SiteAccessibilitySurvey(
        String id,
        String organizationId,
        String siteId,
        Instant surveyAt,
        String source,
        String surveyedBy,
        AccessibilityAttributeValue wheelchairAccess,
        AccessibilityAttributeValue accessibleParking,
        AccessibilityAttributeValue connectorReach,
        AccessibilityAttributeValue approachPath,
        AccessibilityAttributeValue lighting,
        AccessibilityAttributeValue assistanceAvailable,
        String notes,
        String status,
        Instant createdAt
) {
    public static final Duration DEFAULT_STALE_AFTER = Duration.ofDays(365);

    public SiteAccessibilitySurvey {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(organizationId, "organizationId");
        Objects.requireNonNull(siteId, "siteId");
        Objects.requireNonNull(surveyAt, "surveyAt");
        Objects.requireNonNull(source, "source");
        Objects.requireNonNull(surveyedBy, "surveyedBy");
        Objects.requireNonNull(wheelchairAccess, "wheelchairAccess");
        Objects.requireNonNull(accessibleParking, "accessibleParking");
        Objects.requireNonNull(connectorReach, "connectorReach");
        Objects.requireNonNull(approachPath, "approachPath");
        Objects.requireNonNull(lighting, "lighting");
        Objects.requireNonNull(assistanceAvailable, "assistanceAvailable");
        Objects.requireNonNull(status, "status");
        Objects.requireNonNull(createdAt, "createdAt");
    }

    public boolean isStale(Instant now, Duration maxAge) {
        return !surveyAt.plus(maxAge).isAfter(now);
    }

    public boolean matchesVerifiedFilter(AccessibilityAttributeValue requiredWheelchair) {
        if (requiredWheelchair == null) {
            return true;
        }
        if (requiredWheelchair == AccessibilityAttributeValue.UNKNOWN) {
            return wheelchairAccess == AccessibilityAttributeValue.UNKNOWN;
        }
        return wheelchairAccess == requiredWheelchair;
    }
}
