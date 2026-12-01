package com.voltgrid.station.application.ocpi;

import com.voltgrid.station.domain.ocpi.OcpiActivationMode;
import com.voltgrid.station.domain.ocpi.OcpiCredentialStatus;
import com.voltgrid.station.domain.ocpi.OcpiRole;
import com.voltgrid.station.infrastructure.persistence.jpa.JpaOcpiStore;
import com.voltgrid.station.infrastructure.persistence.jpa.OcpiCredentialHandshakeJpaRepository;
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
class JpaOcpiStoreIntegrationTests {

    private static final Instant NOW = Instant.parse("2026-12-01T17:40:00Z");
    private static final String ORG = "org_voltgrid_default";

    @Autowired
    private JpaOcpiStore store;

    @Autowired
    private OcpiCredentialHandshakeJpaRepository repository;

    @BeforeEach
    void clean() {
        repository.deleteAll();
    }

    @Test
    void productionBeanIsJpaNotInMemory() {
        assertThat(store).isInstanceOf(JpaOcpiStore.class);
        assertThat(store).isNotInstanceOf(InMemoryOcpiStore.class);
    }

    @Test
    void negotiateSandboxSurvivesReloadWithLiveDisabled() {
        OcpiReadinessService service = new OcpiReadinessService(store, Clock.fixed(NOW, ZoneOffset.UTC));
        assertThat(service.activationMode()).isEqualTo(OcpiActivationMode.DISABLED);

        var handshake = service.negotiateSandboxCredentials(
                ORG,
                OcpiRole.CPO,
                "LK*PARTNER",
                "sandbox-token-a",
                true,
                true
        );
        assertThat(handshake.status()).isEqualTo(OcpiCredentialStatus.SANDBOX_NEGOTIATED);
        assertThat(handshake.liveSyncAuthorized()).isFalse();
        assertThat(handshake.modulesLiveEnabled()).isEmpty();

        var reloaded = store.findById(handshake.id()).orElseThrow();
        assertThat(reloaded.compat221Requested()).isTrue();
        assertThat(reloaded.modulesAdvertised()).contains("credentials", "sessions");
        assertThat(reloaded.note()).contains("DISABLED");

        assertThatThrownBy(() -> service.enableLiveModuleSync(handshake.id(), "locations"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("DISABLED");
    }
}
