package com.voltgrid.station.application.micromobility;

import com.voltgrid.station.domain.micromobility.BatterySwapMode;
import com.voltgrid.station.domain.micromobility.MicromobilityCompatibility;
import com.voltgrid.station.domain.micromobility.MicromobilityVehicleClass;
import com.voltgrid.station.infrastructure.persistence.jpa.JpaMicromobilityStore;
import com.voltgrid.station.infrastructure.persistence.jpa.MicromobilityEvseCapabilityJpaRepository;
import com.voltgrid.station.infrastructure.persistence.jpa.MicromobilityVehicleProfileJpaRepository;
import com.voltgrid.station.support.PostgresTestConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest(
        properties = {
                "spring.kafka.listener.auto-startup=false",
                "voltgrid.security.require-auth=false",
                "voltgrid.ocpp.auth-required=false",
                "voltgrid.ocpp.require-secure-transport=false",
                "management.otlp.metrics.export.enabled=false"
        }
)
@Import(PostgresTestConfiguration.class)
class JpaMicromobilityStoreIntegrationTests {

    private static final Instant NOW = Instant.parse("2026-12-01T18:10:00Z");
    private static final String ORG = "org_voltgrid_default";

    @Autowired
    private JpaMicromobilityStore store;

    @Autowired
    private MicromobilityVehicleProfileJpaRepository profileRepository;

    @Autowired
    private MicromobilityEvseCapabilityJpaRepository capabilityRepository;

    @BeforeEach
    void clean() {
        capabilityRepository.deleteAll();
        profileRepository.deleteAll();
    }

    @Test
    void productionBeanIsJpaNotInMemory() {
        assertThat(store).isInstanceOf(JpaMicromobilityStore.class);
        assertThat(store).isNotInstanceOf(InMemoryMicromobilityStore.class);
    }

    @Test
    void profileAndCapabilitySurviveReloadWithSwapDisabled() {
        MicromobilityService service = new MicromobilityService(store, Clock.fixed(NOW, ZoneOffset.UTC));
        assertThat(service.batterySwapMode()).isEqualTo(BatterySwapMode.DISABLED);

        var profile = service.registerProfile(
                ORG,
                "driver-mm-1",
                MicromobilityVehicleClass.TWO_WHEELER,
                "TYPE_A",
                1500L,
                16
        );
        var capability = service.registerCapability(
                ORG,
                "station-mm-1",
                1,
                MicromobilityVehicleClass.TWO_WHEELER,
                "TYPE_A",
                true,
                "host-survey",
                NOW
        );
        assertThat(capability.supportsBatterySwap()).isFalse();

        var reloadedProfile = store.findProfile(profile.id()).orElseThrow();
        assertThat(reloadedProfile.vehicleClass()).isEqualTo(MicromobilityVehicleClass.TWO_WHEELER);

        assertThat(service.evaluate(reloadedProfile, "station-mm-1", 1))
                .isEqualTo(MicromobilityCompatibility.COMPATIBLE);

        assertThatThrownBy(() -> service.activateBatterySwap(capability.id()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("DISABLED");
    }
}
