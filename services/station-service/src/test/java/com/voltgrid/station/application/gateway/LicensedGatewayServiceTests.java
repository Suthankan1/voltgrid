package com.voltgrid.station.application.gateway;

import com.voltgrid.station.domain.gateway.GatewayIntentStatus;
import com.voltgrid.station.domain.gateway.GatewayLiveMode;
import com.voltgrid.station.domain.gateway.GatewayPaymentOption;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LicensedGatewayServiceTests {

    private static final Instant NOW = Instant.parse("2026-12-01T08:00:00Z");

    @Test
    void twoOptionsDisabledLiveCaptureAndSignedCallbacks() {
        InMemoryLicensedGatewayStore store = new InMemoryLicensedGatewayStore();
        LicensedGatewayService service = new LicensedGatewayService(store, Clock.fixed(NOW, ZoneOffset.UTC));

        assertThat(service.liveMode()).isEqualTo(GatewayLiveMode.DISABLED);
        assertThat(service.mayCallLiveProvider()).isFalse();
        assertThat(service.compliantPaymentOptions()).containsExactlyInAnyOrder(
                GatewayPaymentOption.HOSTED_CARD_CHECKOUT,
                GatewayPaymentOption.BANK_ACCOUNT_REDIRECT
        );

        var card = service.createSandboxIntent(
                "org-a", "idem-1", "sess-1",
                GatewayPaymentOption.HOSTED_CARD_CHECKOUT,
                new BigDecimal("500.00"),
                Duration.ofMinutes(5)
        );
        assertThat(card.status()).isEqualTo(GatewayIntentStatus.CREATED_SANDBOX);
        assertThat(card.liveCaptureAuthorized()).isFalse();

        var replay = service.createSandboxIntent(
                "org-a", "idem-1", "sess-1",
                GatewayPaymentOption.HOSTED_CARD_CHECKOUT,
                new BigDecimal("500.00"),
                Duration.ofMinutes(5)
        );
        assertThat(replay.id()).isEqualTo(card.id());

        assertThatThrownBy(() -> service.createSandboxIntent(
                "org-a", "idem-1", "sess-2",
                GatewayPaymentOption.HOSTED_CARD_CHECKOUT,
                new BigDecimal("500.00"),
                Duration.ofMinutes(5)
        )).isInstanceOf(IllegalArgumentException.class).hasMessageContaining("idempotencyKey");

        var bank = service.createSandboxIntent(
                "org-a", "idem-2", "sess-2",
                GatewayPaymentOption.BANK_ACCOUNT_REDIRECT,
                new BigDecimal("100.00"),
                Duration.ofMinutes(5)
        );
        assertThat(bank.paymentOption()).isEqualTo(GatewayPaymentOption.BANK_ACCOUNT_REDIRECT);

        service.markPending(card.id());
        String goodSig = service.signSandboxCallback(card.id(), "SUCCESS", new BigDecimal("500.00"), "LKR");
        var success = service.applySignedSandboxCallback(card.id(), "SUCCESS", new BigDecimal("500.00"), "LKR", goodSig);
        assertThat(success.status()).isEqualTo(GatewayIntentStatus.SUCCEEDED_SANDBOX);

        // duplicate callback is idempotent
        var again = service.applySignedSandboxCallback(card.id(), "SUCCESS", new BigDecimal("500.00"), "LKR", goodSig);
        assertThat(again.status()).isEqualTo(GatewayIntentStatus.SUCCEEDED_SANDBOX);

        assertThatThrownBy(() -> service.applySignedSandboxCallback(
                bank.id(), "SUCCESS", new BigDecimal("100.00"), "LKR", "deadbeef"
        )).isInstanceOf(IllegalArgumentException.class).hasMessageContaining("forged");

        String mismatchSig = service.signSandboxCallback(bank.id(), "SUCCESS", new BigDecimal("999.00"), "LKR");
        var uncertain = service.applySignedSandboxCallback(
                bank.id(), "SUCCESS", new BigDecimal("999.00"), "LKR", mismatchSig
        );
        assertThat(uncertain.status()).isEqualTo(GatewayIntentStatus.UNCERTAIN_SANDBOX);

        assertThatThrownBy(() -> service.captureLive(card.id()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("DISABLED");
    }

    @Test
    void declineCancelTimeoutAndExpiry() {
        InMemoryLicensedGatewayStore store = new InMemoryLicensedGatewayStore();
        LicensedGatewayService service = new LicensedGatewayService(store, Clock.fixed(NOW, ZoneOffset.UTC));

        var declineIntent = service.createSandboxIntent(
                "org-b", "d1", "s1", GatewayPaymentOption.HOSTED_CARD_CHECKOUT,
                new BigDecimal("10.00"), Duration.ofMinutes(1)
        );
        String declineSig = service.signSandboxCallback(declineIntent.id(), "DECLINE", new BigDecimal("10.00"), "LKR");
        assertThat(service.applySignedSandboxCallback(
                declineIntent.id(), "DECLINE", new BigDecimal("10.00"), "LKR", declineSig
        ).status()).isEqualTo(GatewayIntentStatus.DECLINED_SANDBOX);

        var cancelIntent = service.createSandboxIntent(
                "org-b", "c1", "s2", GatewayPaymentOption.BANK_ACCOUNT_REDIRECT,
                new BigDecimal("20.00"), Duration.ofMinutes(1)
        );
        String cancelSig = service.signSandboxCallback(cancelIntent.id(), "CANCEL", new BigDecimal("20.00"), "LKR");
        assertThat(service.applySignedSandboxCallback(
                cancelIntent.id(), "CANCEL", new BigDecimal("20.00"), "LKR", cancelSig
        ).status()).isEqualTo(GatewayIntentStatus.CANCELED_SANDBOX);

        var timeoutIntent = service.createSandboxIntent(
                "org-b", "t1", "s3", GatewayPaymentOption.HOSTED_CARD_CHECKOUT,
                new BigDecimal("30.00"), Duration.ofMinutes(1)
        );
        String timeoutSig = service.signSandboxCallback(timeoutIntent.id(), "TIMEOUT", new BigDecimal("30.00"), "LKR");
        assertThat(service.applySignedSandboxCallback(
                timeoutIntent.id(), "TIMEOUT", new BigDecimal("30.00"), "LKR", timeoutSig
        ).status()).isEqualTo(GatewayIntentStatus.UNCERTAIN_SANDBOX);

        var expiring = service.createSandboxIntent(
                "org-b", "e1", "s4", GatewayPaymentOption.BANK_ACCOUNT_REDIRECT,
                new BigDecimal("40.00"), Duration.ofMinutes(1)
        );
        LicensedGatewayService later = new LicensedGatewayService(store, Clock.fixed(NOW.plusSeconds(120), ZoneOffset.UTC));
        assertThat(later.expireIfNeeded(expiring.id()).status()).isEqualTo(GatewayIntentStatus.EXPIRED);
    }
}
