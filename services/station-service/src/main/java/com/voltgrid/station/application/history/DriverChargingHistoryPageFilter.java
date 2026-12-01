package com.voltgrid.station.application.history;

/**
 * Driver-scoped history filter. {@code driverSubjectId} is required; foreign sessions never leak.
 */
public record DriverChargingHistoryPageFilter(
        String driverSubjectId,
        String organizationId,
        String stationId,
        String transactionId
) {
}
