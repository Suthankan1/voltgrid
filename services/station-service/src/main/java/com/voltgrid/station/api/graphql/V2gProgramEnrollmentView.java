package com.voltgrid.station.api.graphql;

import com.voltgrid.station.domain.load.V2gProgramEnrollment;
import com.voltgrid.station.domain.load.V2gProgramStatus;

public record V2gProgramEnrollmentView(
        String id,
        String organizationId,
        String siteId,
        String stationId,
        int evseId,
        String vehicleId,
        String utilityProgramId,
        boolean vehicleCompatible,
        boolean evseCompatible,
        boolean protocolSupportsBidirectional,
        boolean driverOptIn,
        int exportLimitWatts,
        int plannedExportWatts,
        V2gProgramStatus status,
        boolean gridExportAuthorized,
        String rationale,
        int version,
        String createdAt,
        String updatedAt
) {
    public static V2gProgramEnrollmentView from(V2gProgramEnrollment enrollment) {
        return new V2gProgramEnrollmentView(
                enrollment.id(),
                enrollment.organizationId(),
                enrollment.siteId(),
                enrollment.stationId(),
                enrollment.evseId(),
                enrollment.vehicleId(),
                enrollment.utilityProgramId(),
                enrollment.vehicleCompatible(),
                enrollment.evseCompatible(),
                enrollment.protocolSupportsBidirectional(),
                enrollment.driverOptIn(),
                enrollment.exportLimitWatts(),
                enrollment.plannedExportWatts(),
                enrollment.status(),
                enrollment.gridExportAuthorized(),
                enrollment.rationale(),
                enrollment.version(),
                enrollment.createdAt().toString(),
                enrollment.updatedAt().toString()
        );
    }
}
