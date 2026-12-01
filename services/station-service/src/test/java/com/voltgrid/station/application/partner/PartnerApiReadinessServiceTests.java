package com.voltgrid.station.application.partner;

import com.voltgrid.station.domain.partner.PartnerApiActivationMode;
import com.voltgrid.station.domain.partner.PartnerClientStatus;
import com.voltgrid.station.domain.partner.PartnerWebhookStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PartnerApiReadinessServiceTests {

    private static final Instant NOW = Instant.parse("2026-12-01T08:00:00Z");
    private static final Clock CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);

    private PartnerApiReadinessService service;

    @BeforeEach
    void setUp() {
        service = new PartnerApiReadinessService(new InMemoryPartnerApiStore(), CLOCK);
    }

    @Test
    void activationDisabledWithSandboxRegistrationQuotasAndReplayProtection() {
        assertThat(service.activationMode()).isEqualTo(PartnerApiActivationMode.DISABLED);
        assertThat(service.mayAuthorizeLivePartnerTraffic()).isFalse();

        var client = service.registerSandboxClient(
                "org-a", "partner-key-1", "secret-api-key",
                Set.of("locations:read", "sessions:read"), 60, "idem-client-1"
        );
        assertThat(client.status()).isEqualTo(PartnerClientStatus.SANDBOX_READY);
        assertThat(client.liveTrafficAuthorized()).isFalse();
        assertThat(client.keyFingerprintSha256()).hasSize(64);

        assertThatThrownBy(() -> service.registerSandboxClient(
                "org-a", "partner-key-1", "other-key",
                Set.of("locations:read"), 60, "idem-client-1"
        )).isInstanceOf(IllegalArgumentException.class).hasMessageContaining("idempotency");

        assertThatThrownBy(() -> service.registerSandboxClient(
                "org-a", "bad", "x", Set.of("admin:write"), 60, "idem-client-2"
        )).isInstanceOf(IllegalArgumentException.class).hasMessageContaining("scopes");

        var webhook = service.registerSandboxWebhook(
                "org-a", client.id(), "https://partner.example/hooks",
                "signing-secret", Set.of("session.ended"), "idem-hook-1"
        );
        assertThat(webhook.status()).isEqualTo(PartnerWebhookStatus.SANDBOX_READY);
        assertThat(webhook.liveDeliveryAuthorized()).isFalse();

        assertThat(service.withinQuota(60, 60)).isTrue();
        assertThat(service.withinQuota(61, 60)).isFalse();

        assertThatThrownBy(() -> service.deliverLiveWebhook(webhook.id(), "{}"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("DISABLED");
    }
}
