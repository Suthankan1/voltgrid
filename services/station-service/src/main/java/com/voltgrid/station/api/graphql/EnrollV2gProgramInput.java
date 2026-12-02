package com.voltgrid.station.api.graphql;

public record EnrollV2gProgramInput(
        String organizationId,
        String siteId,
        String stationId,
        Integer evseId,
        String vehicleId,
        String utilityProgramId,
        Boolean vehicleCompatible,
        Boolean evseCompatible,
        Boolean protocolSupportsBidirectional,
        Boolean driverOptIn,
        Integer exportLimitWatts,
        Integer requestedExportWatts
) {
}
