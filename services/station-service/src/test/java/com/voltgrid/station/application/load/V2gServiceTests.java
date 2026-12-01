package com.voltgrid.station.application.load;

import com.voltgrid.station.domain.load.V2gActivationMode;
import com.voltgrid.station.domain.load.V2gProgramStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class V2gServiceTests {

    private static final Instant NOW = Instant.parse("2026-12-01T08:00:00Z");
    private static final Clock CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);

    private V2gService service;
    private InMemoryV2gStore store;

    @BeforeEach
    void setUp() {
        store = new InMemoryV2gStore();
        service = new V2gService(store, CLOCK);
    }

    @Test
    void activationDisabledAndRejectsUnsafeOrUnauthorizedExport() {
        assertThat(service.activationMode()).isEqualTo(V2gActivationMode.DISABLED);

        assertThatThrownBy(() -> service.enroll(
                "org-a", "site-1", "ST-1", 1, "veh-1", "util-1",
                true, true, true, true, 5000, 9000
        )).isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("exportLimitWatts");

        var noOptIn = service.enroll(
                "org-a", "site-1", "ST-1", 1, "veh-1", "util-1",
                true, true, true, false, 5000, 2000
        );
        assertThat(noOptIn.status()).isEqualTo(V2gProgramStatus.REJECTED);

        var incompatible = service.enroll(
                "org-a", "site-1", "ST-1", 1, "veh-1", "util-1",
                false, true, true, true, 5000, 2000
        );
        assertThat(incompatible.status()).isEqualTo(V2gProgramStatus.REJECTED);

        var recorded = service.enroll(
                "org-a", "site-1", "ST-1", 1, "veh-1", "util-1",
                true, true, true, true, 5000, 2000
        );
        assertThat(recorded.status()).isEqualTo(V2gProgramStatus.OPT_IN_RECORDED);
        assertThat(recorded.plannedExportWatts()).isEqualTo(2000);
        assertThat(recorded.gridExportAuthorized()).isFalse();
        assertThat(service.mayDispatchBidirectionalSession(recorded)).isFalse();
        assertThat(store.findById(incompatible.id())).get()
                .extracting(e -> e.status())
                .isEqualTo(V2gProgramStatus.REJECTED);

        var replacement = service.enroll(
                "org-a", "site-1", "ST-1", 1, "veh-2", "util-1",
                true, true, true, true, 5000, 1000
        );
        assertThat(replacement.status()).isEqualTo(V2gProgramStatus.OPT_IN_RECORDED);
        assertThat(store.findById(recorded.id())).get()
                .extracting(e -> e.status())
                .isEqualTo(V2gProgramStatus.SUPERSEDED);

        assertThatThrownBy(() -> service.authorizeGridExport(replacement.id()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("DISABLED");
    }
}
