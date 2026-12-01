package com.voltgrid.station.application.vehicle;

import com.voltgrid.station.domain.evse.ConnectorPowerType;
import com.voltgrid.station.domain.vehicle.DriverVehicleStatus;
import com.voltgrid.station.domain.vehicle.VehicleCatalogueMode;
import com.voltgrid.station.infrastructure.persistence.jpa.DriverVehicleJpaRepository;
import com.voltgrid.station.infrastructure.persistence.jpa.JpaDriverVehicleStore;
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
class JpaDriverVehicleStoreIntegrationTests {

    private static final Instant NOW = Instant.parse("2026-12-01T15:00:00Z");

    @Autowired
    private JpaDriverVehicleStore store;

    @Autowired
    private DriverVehicleJpaRepository repository;

    @BeforeEach
    void clean() {
        repository.deleteAll();
    }

    @Test
    void productionBeanIsJpaNotInMemory() {
        assertThat(store).isInstanceOf(JpaDriverVehicleStore.class);
        assertThat(store).isNotInstanceOf(InMemoryDriverVehicleStore.class);
    }

    @Test
    void createDefaultAndSoftDeleteSurviveReloadWithCatalogueGated() {
        DriverVehicleService service = new DriverVehicleService(
                store,
                Clock.fixed(NOW, ZoneOffset.UTC)
        );
        assertThat(service.catalogueMode()).isEqualTo(VehicleCatalogueMode.UNVERIFIED_ONLY);

        var first = service.createUserDeclared(
                "org_voltgrid_default",
                "driver-veh-1",
                "Leaf",
                "CCS2",
                ConnectorPowerType.DC,
                false
        );
        assertThat(first.isDefault()).isTrue();
        assertThat(first.status()).isEqualTo(DriverVehicleStatus.ACTIVE);

        var second = service.createUserDeclared(
                "org_voltgrid_default",
                "driver-veh-1",
                "Zoe",
                "TYPE2",
                ConnectorPowerType.AC,
                true
        );
        assertThat(second.isDefault()).isTrue();

        var reloaded = store.findById(first.id()).orElseThrow();
        assertThat(reloaded.isDefault()).isFalse();
        assertThat(reloaded.connectorStandard()).isEqualTo("CCS2");

        assertThat(store.listActiveByDriver("org_voltgrid_default", "driver-veh-1")).hasSize(2);

        var deleted = service.softDelete(second.id(), "org_voltgrid_default", "driver-veh-1");
        assertThat(deleted.status()).isEqualTo(DriverVehicleStatus.DELETED);
        assertThat(store.listActiveByDriver("org_voltgrid_default", "driver-veh-1"))
                .extracting(v -> v.id())
                .containsExactly(first.id());
        assertThat(store.findById(first.id()).orElseThrow().isDefault()).isTrue();

        assertThatThrownBy(() -> service.setDefault(first.id(), "org_voltgrid_default", "driver-other"))
                .isInstanceOf(VehicleAccessDeniedException.class);
    }
}
