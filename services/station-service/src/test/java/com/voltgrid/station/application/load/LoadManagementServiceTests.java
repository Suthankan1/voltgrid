package com.voltgrid.station.application.load;

import com.voltgrid.station.domain.load.DynamicLoadControlMode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LoadManagementServiceTests {

    private static final Instant NOW = Instant.parse("2026-12-01T08:00:00Z");
    private static final Clock CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);

    private LoadManagementService service;

    @BeforeEach
    void setUp() {
        service = new LoadManagementService(new InMemoryLoadManagementStore(), CLOCK);
        service.publishImportLimit(
                "org-a", "site-1", 100, 3, "electrical-survey", "ee-partner", NOW.minusSeconds(60)
        );
    }

    @Test
    void dynamicControlStaysDisabledAndStaticAllocRespectsLimit() {
        assertThat(service.dynamicMode()).isEqualTo(DynamicLoadControlMode.DISABLED);
        assertThatThrownBy(() -> service.dispatchDynamicProfile("ST-1", 1, 32))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("DISABLED");

        service.allocateStatic("org-a", "site-1", "ST-1", 1, 40);
        service.allocateStatic("org-a", "site-1", "ST-1", 2, 40);
        assertThat(service.remainingAmps("site-1")).isEqualTo(20);

        assertThatThrownBy(() -> service.allocateStatic("org-a", "site-1", "ST-2", 1, 30))
                .isInstanceOf(SiteImportLimitExceededException.class);
    }

    @Test
    void requiresActiveImportLimit() {
        assertThatThrownBy(() -> service.allocateStatic("org-a", "site-missing", "ST-9", 1, 10))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("No active import limit");
    }
}
