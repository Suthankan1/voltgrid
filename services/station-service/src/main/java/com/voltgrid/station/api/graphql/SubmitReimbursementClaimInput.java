package com.voltgrid.station.api.graphql;

public record SubmitReimbursementClaimInput(
        String organizationId,
        String fleetId,
        String driverSubjectId,
        String vehicleId,
        String chargingType,
        String evidenceRef,
        String sessionRef,
        Integer energyWh
) {
}
