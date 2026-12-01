package com.voltgrid.station.application.micromobility;

import com.voltgrid.station.domain.micromobility.BatterySwapMode;
import com.voltgrid.station.domain.micromobility.MicromobilityCompatibility;
import com.voltgrid.station.domain.micromobility.MicromobilityVehicleClass;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MicromobilityServiceTests {

    private static final Instant NOW = Instant.parse("2026-12-01T08:00:00Z");
    private static final Clock CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);

    private MicromobilityService service;

    @BeforeEach
    void setUp() {
        service = new MicromobilityService(new InMemoryMicromobilityStore(), CLOCK);
    }

    @Test
    void batterySwapStaysDisabledAndCompatibilityIsDeterministic() {
        assertThat(service.batterySwapMode()).isEqualTo(BatterySwapMode.DISABLED);

        var profile = service.registerProfile(
                "org-a", "driver-1", MicromobilityVehicleClass.TWO_WHEELER, "GB/T-DC", 3000L, 15
        );
        assertThat(service.evaluate(profile, "ST-1", 1)).isEqualTo(MicromobilityCompatibility.UNKNOWN);

        service.registerCapability(
                "org-a", "ST-1", 1, MicromobilityVehicleClass.TWO_WHEELER, "GB/T-DC",
                true, "hardware-survey", NOW
        );
        assertThat(service.evaluate(profile, "ST-1", 1)).isEqualTo(MicromobilityCompatibility.COMPATIBLE);

        var trike = service.registerProfile(
                "org-a", "driver-2", MicromobilityVehicleClass.THREE_WHEELER, "Type2", 5000L, 16
        );
        assertThat(service.evaluate(trike, "ST-1", 1)).isEqualTo(MicromobilityCompatibility.INCOMPATIBLE);

        assertThatThrownBy(() -> service.activateBatterySwap("any"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("DISABLED");
    }
}
