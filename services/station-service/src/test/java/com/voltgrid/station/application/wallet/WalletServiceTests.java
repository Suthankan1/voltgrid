package com.voltgrid.station.application.wallet;

import com.voltgrid.station.domain.wallet.WalletLiveMode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class WalletServiceTests {

    private static final Instant NOW = Instant.parse("2026-12-01T08:00:00Z");
    private static final Clock CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);

    private WalletService service;

    @BeforeEach
    void setUp() {
        service = new WalletService(new InMemoryWalletStore(), CLOCK);
    }

    @Test
    void liveMoneyMovementDisabledWithSandboxHolds() {
        assertThat(service.liveMode()).isEqualTo(WalletLiveMode.DISABLED);
        assertThat(service.mayPayoutOrTopUpLive()).isFalse();

        var account = service.openSandboxAccount("org-a", "driver-1");
        assertThat(account.liveMoneyMovementAuthorized()).isFalse();

        var credited = service.creditSandbox(account.id(), new BigDecimal("500.00"), "idem-1");
        assertThat(credited.availableBalanceLkr()).isEqualByComparingTo("500.00");

        var held = service.holdForSession(credited.id(), new BigDecimal("100.00"));
        assertThat(held.availableBalanceLkr()).isEqualByComparingTo("400.00");
        assertThat(held.heldBalanceLkr()).isEqualByComparingTo("100.00");

        assertThatThrownBy(() -> service.holdForSession(held.id(), new BigDecimal("500.00")))
                .isInstanceOf(IllegalArgumentException.class);

        assertThatThrownBy(() -> service.captureLive(held.id(), new BigDecimal("50.00")))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("DISABLED");
    }
}
