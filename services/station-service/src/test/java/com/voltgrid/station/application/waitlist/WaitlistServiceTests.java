package com.voltgrid.station.application.waitlist;

import com.voltgrid.station.domain.waitlist.GuaranteedStartTimeMode;
import com.voltgrid.station.domain.waitlist.WaitlistStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class WaitlistServiceTests {

    private static final Instant NOW = Instant.parse("2026-12-01T08:00:00Z");
    private static final Clock CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);

    private WaitlistService service;

    @BeforeEach
    void setUp() {
        service = new WaitlistService(new InMemoryWaitlistStore(), CLOCK);
    }

    @Test
    void neverGuaranteesStartAndMarksSparseEtaUncertain() {
        assertThat(service.guaranteedStartMode()).isEqualTo(GuaranteedStartTimeMode.DISABLED);

        var sparse = service.join("org-a", "driver-1", "ST-1", 1, 2, 600);
        assertThat(sparse.position()).isEqualTo(1);
        assertThat(sparse.etaUncertain()).isTrue();
        assertThat(sparse.etaSeconds()).isNull();
        assertThat(service.mayClaimGuaranteedStartTime(sparse)).isFalse();

        var richer = service.join("org-a", "driver-2", "ST-1", 1, 10, 600);
        assertThat(richer.position()).isEqualTo(2);
        assertThat(richer.etaSeconds()).isEqualTo(1200);
        assertThat(richer.etaUncertain()).isTrue();
    }

    @Test
    void queuesWithIdenticalStationNamesHaveIndependentPositions() {
        service.join("org-a", "driver-a", "shared", 1, 0, null);
        var first = service.join("org-b", "driver-b", "shared", 1, 0, null);
        assertThat(first.position()).isEqualTo(1);
    }

    @Test
    void paddedIdentifiersReferToTheSameQueueMembership() {
        service.join("org-a", "driver", "ST-1", 1, 0, null);
        assertThatThrownBy(() -> service.join(" org-a ", " driver ", " ST-1 ", 1, 0, null))
                .isInstanceOf(DuplicateWaitlistException.class);
    }

    @Test
    void unrepresentableEstimateLeavesJoinIntact() {
        service.join("org", "one", "ST", 1, 5, 300);
        var next = service.join("org", "two", "ST", 1, 5, Integer.MAX_VALUE);
        assertThat(next.etaSeconds()).isNull();
        assertThat(next.etaUncertain()).isTrue();
    }

    @Test
    void joiningAfterACancellationPreservesQueueOrderAndUsesActiveCountForEta() {
        var first = service.join("org", "one", "ST", 1, 5, 30);
        var second = service.join("org", "two", "ST", 1, 5, 30);
        service.cancel(first.id(), "one");
        var third = service.join("org", "three", "ST", 1, 5, 30);
        assertThat(third.position()).isGreaterThan(second.position());
        assertThat(third.etaSeconds()).isEqualTo(60);
    }

    @Test
    void rejectsDuplicateAndSupportsCancelExpire() {
        var first = service.join("org-a", "driver-1", "ST-2", 1, 10, 300);
        assertThatThrownBy(() -> service.join("org-a", "driver-1", "ST-2", 1, 10, 300))
                .isInstanceOf(DuplicateWaitlistException.class);

        assertThat(service.cancel(first.id(), "driver-1").status()).isEqualTo(WaitlistStatus.CANCELED);

        InMemoryWaitlistStore shared = new InMemoryWaitlistStore();
        WaitlistService early = new WaitlistService(shared, CLOCK);
        WaitlistService late = new WaitlistService(shared, Clock.fixed(NOW.plusSeconds(31 * 60), ZoneOffset.UTC));
        var entry = early.join("org-a", "driver-9", "ST-9", 1, 10, 300);
        assertThat(late.expireIfNeeded(entry.id()).status()).isEqualTo(WaitlistStatus.EXPIRED);
    }
}
