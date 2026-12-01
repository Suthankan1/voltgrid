package com.voltgrid.station.application.partner;

import com.voltgrid.station.domain.partner.PartnerApiActivationMode;
import com.voltgrid.station.domain.partner.PartnerClientStatus;
import com.voltgrid.station.domain.partner.PartnerWebhookStatus;
import com.voltgrid.station.infrastructure.persistence.jpa.JpaPartnerApiStore;
import com.voltgrid.station.infrastructure.persistence.jpa.PartnerApiClientJpaRepository;
import com.voltgrid.station.infrastructure.persistence.jpa.PartnerApiIdempotencyKeyJpaRepository;
import com.voltgrid.station.infrastructure.persistence.jpa.PartnerWebhookSubscriptionJpaRepository;
import com.voltgrid.station.support.PostgresTestConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Set;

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
class JpaPartnerApiStoreIntegrationTests {

    private static final Instant NOW = Instant.parse("2026-12-01T17:30:00Z");
    private static final String ORG = "org_voltgrid_default";

    @Autowired
    private JpaPartnerApiStore store;

    @Autowired
    private PartnerApiClientJpaRepository clientRepository;

    @Autowired
    private PartnerWebhookSubscriptionJpaRepository webhookRepository;

    @Autowired
    private PartnerApiIdempotencyKeyJpaRepository idempotencyRepository;

    @BeforeEach
    void clean() {
        webhookRepository.deleteAll();
        clientRepository.deleteAll();
        idempotencyRepository.deleteAll();
    }

    @Test
    void productionBeanIsJpaNotInMemory() {
        assertThat(store).isInstanceOf(JpaPartnerApiStore.class);
        assertThat(store).isNotInstanceOf(InMemoryPartnerApiStore.class);
    }

    @Test
    void registerClientAndWebhookSurviveReloadWithLiveDisabled() {
        PartnerApiReadinessService service = new PartnerApiReadinessService(
                store,
                Clock.fixed(NOW, ZoneOffset.UTC)
        );
        assertThat(service.activationMode()).isEqualTo(PartnerApiActivationMode.DISABLED);

        var client = service.registerSandboxClient(
                ORG,
                "fleet-partner-key",
                "sandbox-api-key-material",
                Set.of("locations:read", "sessions:read"),
                60,
                "idem-partner-client-1"
        );
        assertThat(client.status()).isEqualTo(PartnerClientStatus.SANDBOX_READY);
        assertThat(client.liveTrafficAuthorized()).isFalse();

        var webhook = service.registerSandboxWebhook(
                ORG,
                client.id(),
                "https://partner.example/hooks/voltgrid",
                "sandbox-signing-secret",
                Set.of("session.started"),
                "idem-partner-webhook-1"
        );
        assertThat(webhook.status()).isEqualTo(PartnerWebhookStatus.SANDBOX_READY);
        assertThat(webhook.liveDeliveryAuthorized()).isFalse();

        var reloadedClient = store.findClient(client.id()).orElseThrow();
        assertThat(reloadedClient.scopes()).containsExactlyInAnyOrder("locations:read", "sessions:read");
        assertThat(reloadedClient.note()).contains("DISABLED");

        var reloadedWebhook = store.findWebhook(webhook.id()).orElseThrow();
        assertThat(reloadedWebhook.eventTypes()).containsExactly("session.started");

        assertThat(store.claimIdempotencyKey(ORG, "idem-partner-client-1")).isFalse();

        assertThatThrownBy(() -> service.deliverLiveWebhook(webhook.id(), "{}"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("DISABLED");
    }
}
