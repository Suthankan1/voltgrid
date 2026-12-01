package com.voltgrid.station.domain.vehicle;

import com.voltgrid.station.domain.evse.ConnectorPowerType;

import java.time.Instant;
import java.util.Objects;

public record VehicleCatalogueEntry(
        String id,
        String make,
        String model,
        Integer modelYear,
        String connectorStandard,
        ConnectorPowerType powerType,
        String catalogueVersion,
        String provenance,
        VehicleCatalogueVerificationStatus verificationStatus,
        Instant createdAt
) {
    public VehicleCatalogueEntry {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(make, "make");
        Objects.requireNonNull(model, "model");
        Objects.requireNonNull(catalogueVersion, "catalogueVersion");
        Objects.requireNonNull(provenance, "provenance");
        Objects.requireNonNull(verificationStatus, "verificationStatus");
        Objects.requireNonNull(createdAt, "createdAt");
    }
}
