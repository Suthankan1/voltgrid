package com.voltgrid.station.application.lankaqr;

import com.voltgrid.station.domain.lankaqr.LankaQrCaptureMode;
import com.voltgrid.station.domain.lankaqr.LankaQrIntentStatus;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LankaQrServiceTests {

    private static final Instant NOW = Instant.parse("2026-12-01T08:00:00Z");

    @Test
    void liveCaptureDisabledWithExpiryAndReplayProtection() {
        InMemoryLankaQrStore store = new InMemoryLankaQrStore();
        LankaQrService service = new LankaQrService(store, Clock.fixed(NOW, ZoneOffset.UTC));

        assertThat(service.captureMode()).isEqualTo(LankaQrCaptureMode.DISABLED);
        assertThat(service.mayCallLiveAcquirer()).isFalse();

        var intent = service.createSandboxIntent(
                "org-a", "ord-1", "sess-1", new BigDecimal("250.00"), Duration.ofMinutes(1)
        );
        assertThat(intent.status()).isEqualTo(LankaQrIntentStatus.CREATED_SANDBOX);
        assertThat(intent.liveCaptureAuthorized()).isFalse();

        assertThatThrownBy(() -> service.createSandboxIntent(
                "org-a", "ord-1", "sess-2", new BigDecimal("10.00"), Duration.ofMinutes(1)
        )).isInstanceOf(IllegalArgumentException.class).hasMessageContaining("orderReference");

        LankaQrService later = new LankaQrService(store, Clock.fixed(NOW.plusSeconds(120), ZoneOffset.UTC));
        var expired = later.expireIfNeeded(intent.id());
        assertThat(expired.status()).isEqualTo(LankaQrIntentStatus.EXPIRED);

        assertThatThrownBy(() -> service.captureLive(intent.id()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("DISABLED");
    }
}
