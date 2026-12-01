package com.voltgrid.station.api.graphql;

public record RecordAccessibilitySurveyInput(
        String organizationId,
        String siteId,
        String surveyAt,
        String source,
        String wheelchairAccess,
        String accessibleParking,
        String connectorReach,
        String approachPath,
        String lighting,
        String assistanceAvailable,
        String notes
) {
}
