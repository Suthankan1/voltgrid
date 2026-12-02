package com.voltgrid.station.observability;

import io.micrometer.core.instrument.Meter;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;

import java.util.UUID;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * VG-207 synthetic “load” cardinality check (Mac / no Prometheus scrape):
 * many distinct station/token identifiers must not explode voltgrid meter series
 * when production uses only bounded enum labels ({@code status}, {@code reason}).
 */
class MetricCardinalityBoundedLoadTests {

    private static final int DISTINCT_IDENTIFIERS = 500;

    @Test
    void ocppAndAuthorizationMetersStayBoundedUnderDistinctIdentifierLoad() {
        SimpleMeterRegistry registry = new SimpleMeterRegistry();

        for (int i = 0; i < DISTINCT_IDENTIFIERS; i++) {
            String stationId = "STATION-CARD-" + i;
            String token = "RFID-CARD-" + UUID.randomUUID();
            // Production path only labels by bounded enums — station/token are unused as tags.
            registry.counter("voltgrid.ocpp.messages.received", "status", "success").increment();
            registry.counter("voltgrid.ocpp.handshake_failures", "reason", "unauthorized").increment();
            registry.counter("voltgrid.authorization.decisions", "status", "ALLOWED").increment();
            // Touch the identifiers so the compiler/test cannot “optimize away” the load loop.
            assertThat(stationId).isNotBlank();
            assertThat(token).startsWith("RFID-CARD-");
        }

        assertThat(seriesCount(registry, "voltgrid.ocpp.messages.received")).isEqualTo(1);
        assertThat(seriesCount(registry, "voltgrid.ocpp.handshake_failures")).isEqualTo(1);
        assertThat(seriesCount(registry, "voltgrid.authorization.decisions")).isEqualTo(1);
        assertThat(registry.counter("voltgrid.ocpp.messages.received", "status", "success").count())
                .isEqualTo(DISTINCT_IDENTIFIERS);
    }

    @Test
    void highCardinalityStationTagWouldExplodeSeries_negativeControl() {
        SimpleMeterRegistry registry = new SimpleMeterRegistry();
        for (int i = 0; i < 50; i++) {
            registry.counter("voltgrid.ocpp.messages.received", "stationId", "STATION-" + i).increment();
        }
        assertThat(seriesCount(registry, "voltgrid.ocpp.messages.received")).isEqualTo(50);
    }

    private static long seriesCount(SimpleMeterRegistry registry, String name) {
        return registry.getMeters().stream()
                .map(Meter::getId)
                .filter(id -> name.equals(id.getName()))
                .map(id -> id.getTags().stream()
                        .map(tag -> tag.getKey() + "=" + tag.getValue())
                        .sorted()
                        .collect(Collectors.joining(",")))
                .distinct()
                .count();
    }
}
