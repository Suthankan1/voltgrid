package com.voltgrid.station.api.graphql;

public record CancelWaitlistEntryInput(
        String organizationId,
        String entryId
) {
}
