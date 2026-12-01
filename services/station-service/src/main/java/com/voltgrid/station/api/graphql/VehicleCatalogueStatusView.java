package com.voltgrid.station.api.graphql;

import com.voltgrid.station.application.vehicle.DriverVehicleService;

/**
 * DRV-03 catalogue gate. Verified promotion and performance claims stay off.
 */
public record VehicleCatalogueStatusView(
        String catalogueMode,
        boolean verifiedCataloguePromotionEnabled,
        boolean chargeCurveClaimAllowed,
        boolean arrivalRangeClaimAllowed
) {
    public static VehicleCatalogueStatusView current() {
        return new VehicleCatalogueStatusView(
                DriverVehicleService.CATALOGUE_MODE.name(),
                false,
                false,
                false
        );
    }
}
