package com.voltgrid.station.api.graphql;

import com.voltgrid.station.domain.accessibility.AccessibilityAttributeValue;
import com.voltgrid.station.domain.accessibility.SiteAccessibilitySurvey;

import java.time.Instant;

public record SiteAccessibilitySurveyView(
        String id,
        String organizationId,
        String siteId,
        String surveyAt,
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
        boolean stale,
        String createdAt
) {
    public static SiteAccessibilitySurveyView from(SiteAccessibilitySurvey survey, Instant now) {
        return new SiteAccessibilitySurveyView(
                survey.id(),
                survey.organizationId(),
                survey.siteId(),
                survey.surveyAt().toString(),
                survey.source(),
                survey.surveyedBy(),
                survey.wheelchairAccess(),
                survey.accessibleParking(),
                survey.connectorReach(),
                survey.approachPath(),
                survey.lighting(),
                survey.assistanceAvailable(),
                survey.notes(),
                survey.status(),
                survey.isStale(now, SiteAccessibilitySurvey.DEFAULT_STALE_AFTER),
                survey.createdAt().toString()
        );
    }
}
