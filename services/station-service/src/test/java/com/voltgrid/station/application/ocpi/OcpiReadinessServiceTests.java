package com.voltgrid.station.application.ocpi;

import com.voltgrid.station.domain.ocpi.OcpiActivationMode;
import com.voltgrid.station.domain.ocpi.OcpiCredentialStatus;
import com.voltgrid.station.domain.ocpi.OcpiRole;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class OcpiReadinessServiceTests {

    private static final Instant NOW = Instant.parse("2026-12-01T08:00:00Z");
    private static final Clock CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);

    private OcpiReadinessService service;

    @BeforeEach
    void setUp() {
        service = new OcpiReadinessService(new InMemoryOcpiStore(), CLOCK);
    }

    @Test
    void activationDisabledAndSandboxNegotiationOnly() {
        assertThat(service.activationMode()).isEqualTo(OcpiActivationMode.DISABLED);
        assertThat(service.maySyncLivePartnerData()).isFalse();

        var rejected = service.negotiateSandboxCredentials(
                "org-a", OcpiRole.CPO, "NL*AVA", "token-a", true, false
        );
        assertThat(rejected.status()).isEqualTo(OcpiCredentialStatus.REJECTED);
        assertThat(rejected.modulesLiveEnabled()).isEmpty();

        var negotiated = service.negotiateSandboxCredentials(
                "org-a", OcpiRole.EMSP, "LK*VGD", "token-b", true, true
        );
        assertThat(negotiated.status()).isEqualTo(OcpiCredentialStatus.SANDBOX_NEGOTIATED);
        assertThat(negotiated.targetVersion()).isEqualTo("2.3");
        assertThat(negotiated.compat221Requested()).isTrue();
        assertThat(negotiated.liveSyncAuthorized()).isFalse();
        assertThat(negotiated.modulesAdvertised()).contains("locations", "cdrs", "commands");
        assertThat(negotiated.modulesLiveEnabled()).isEmpty();

        assertThatThrownBy(() -> service.enableLiveModuleSync(negotiated.id(), "locations"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("DISABLED");
    }
}
