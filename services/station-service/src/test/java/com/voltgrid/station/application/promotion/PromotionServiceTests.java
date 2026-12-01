package com.voltgrid.station.application.promotion;

import com.voltgrid.station.domain.promotion.PromotionApplicationMode;
import com.voltgrid.station.domain.promotion.PromotionKind;
import com.voltgrid.station.domain.promotion.PromotionRuleStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PromotionServiceTests {

    private static final Instant NOW = Instant.parse("2026-12-01T08:00:00Z");
    private static final Clock CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);

    private PromotionService service;

    @BeforeEach
    void setUp() {
        service = new PromotionService(new InMemoryPromotionStore(), CLOCK);
    }

    @Test
    void liveApplicationDisabledAndDisclosureRequired() {
        assertThat(service.applicationMode()).isEqualTo(PromotionApplicationMode.DISABLED);
        assertThat(service.mayMutateHistoricBills()).isFalse();

        var rule = service.publishSandboxRule(
                "org-a", "site-1", PromotionKind.PERCENT_DISCOUNT,
                "10% off-peak discount disclosed before start",
                new BigDecimal("10.00"), NOW, NOW.plusSeconds(86400)
        );
        assertThat(rule.status()).isEqualTo(PromotionRuleStatus.PUBLISHED_SANDBOX);
        assertThat(rule.liveApplicationAuthorized()).isFalse();

        assertThatThrownBy(() -> service.publishSandboxRule(
                "org-a", null, PromotionKind.PERCENT_DISCOUNT, "x",
                new BigDecimal("150"), NOW, null
        )).isInstanceOf(IllegalArgumentException.class);

        assertThatThrownBy(() -> service.applyLiveToSession(rule.id(), "tx-1"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("DISABLED");
    }
}
