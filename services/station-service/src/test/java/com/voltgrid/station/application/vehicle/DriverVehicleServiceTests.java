package com.voltgrid.station.application.vehicle;

import com.voltgrid.station.domain.evse.ConnectorCapability;
import com.voltgrid.station.domain.evse.ConnectorPowerType;
import com.voltgrid.station.domain.vehicle.CompatibilityDecision;
import com.voltgrid.station.domain.vehicle.DriverVehicle;
import com.voltgrid.station.domain.vehicle.DriverVehicleStatus;
import com.voltgrid.station.domain.vehicle.VehicleCatalogueMode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class DriverVehicleServiceTests {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-01T07:00:00Z"), ZoneOffset.UTC);

    private DriverVehicleService vehicles;
    private EvseCompatibilityService compatibility;

    @BeforeEach
    void setUp() {
        vehicles = new DriverVehicleService(new InMemoryDriverVehicleStore(), CLOCK);
        compatibility = new EvseCompatibilityService();
    }

    @Test
    void catalogueModeStaysUnverifiedOnly() {
        assertThat(vehicles.catalogueMode()).isEqualTo(VehicleCatalogueMode.UNVERIFIED_ONLY);
    }

    @Test
    void multipleVehiclesDefaultSelectionAndOwnershipIsolation() {
        DriverVehicle first = vehicles.createUserDeclared(
                "org-a", "driver-1", "Leaf", "CCS2", ConnectorPowerType.DC, false
        );
        assertThat(first.isDefault()).isTrue();

        DriverVehicle second = vehicles.createUserDeclared(
                "org-a", "driver-1", "Zoe", "TYPE2", ConnectorPowerType.AC, true
        );
        assertThat(second.isDefault()).isTrue();
        assertThat(vehicles.listActive("org-a", "driver-1")).hasSize(2);
        assertThat(vehicles.listActive("org-a", "driver-1").stream().filter(DriverVehicle::isDefault)).hasSize(1);

        vehicles.createUserDeclared("org-a", "driver-2", "Other", "CCS2", ConnectorPowerType.DC, true);
        assertThatThrownBy(() -> vehicles.setDefault(first.id(), "org-a", "driver-2"))
                .isInstanceOf(VehicleAccessDeniedException.class);
        assertThatThrownBy(() -> vehicles.softDelete(first.id(), "org-b", "driver-1"))
                .isInstanceOf(VehicleAccessDeniedException.class);
    }

    @Test
    void softDeletePreservesRecordAndReassignsDefault() {
        DriverVehicle a = vehicles.createUserDeclared(
                "org-a", "driver-1", "A", "CCS2", ConnectorPowerType.DC, true
        );
        DriverVehicle b = vehicles.createUserDeclared(
                "org-a", "driver-1", "B", "TYPE2", ConnectorPowerType.AC, false
        );
        DriverVehicle deleted = vehicles.softDelete(a.id(), "org-a", "driver-1");
        assertThat(deleted.status()).isEqualTo(DriverVehicleStatus.DELETED);
        assertThat(vehicles.listActive("org-a", "driver-1")).extracting(DriverVehicle::id).containsExactly(b.id());
        assertThat(vehicles.listActive("org-a", "driver-1").get(0).isDefault()).isTrue();
    }

    @Test
    void compatibilityIsDeterministicWithoutInventingSpeed() {
        DriverVehicle ccsDc = vehicles.createUserDeclared(
                "org-a", "driver-1", "CCS car", "CCS2", ConnectorPowerType.DC, true
        );
        DriverVehicle unknown = vehicles.createUserDeclared(
                "org-a", "driver-1", "Unknown car", null, null, false
        );

        assertThat(compatibility.evaluate(ccsDc, new ConnectorCapability(
                "CCS2", ConnectorPowerType.DC, null, null, null
        ))).isEqualTo(CompatibilityDecision.COMPATIBLE);

        assertThat(compatibility.evaluate(ccsDc, new ConnectorCapability(
                "TYPE2", ConnectorPowerType.AC, null, null, null
        ))).isEqualTo(CompatibilityDecision.INCOMPATIBLE);

        assertThat(compatibility.evaluate(ccsDc, new ConnectorCapability(
                "CCS2", null, null, null, null
        ))).isEqualTo(CompatibilityDecision.UNKNOWN);

        assertThat(compatibility.evaluate(unknown, new ConnectorCapability(
                "CCS2", ConnectorPowerType.DC, null, null, null
        ))).isEqualTo(CompatibilityDecision.UNKNOWN);

        assertThat(compatibility.evaluate(unknown, new ConnectorCapability(
                null, null, null, null, null
        ))).isEqualTo(CompatibilityDecision.UNKNOWN);
    }
}
