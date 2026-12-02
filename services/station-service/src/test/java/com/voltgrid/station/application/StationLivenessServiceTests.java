package com.voltgrid.station.application;

import com.voltgrid.station.domain.ChargingStation;
import com.voltgrid.station.domain.StationStatus;
import com.voltgrid.station.messaging.event.StationStatusChangedEvent;
import com.voltgrid.station.messaging.outbox.StationStatusOutboxWriter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StationLivenessServiceTests {

    @Mock
    private StationReader stationReader;

    @Mock
    private StationWriter stationWriter;

    @Mock
    private StationStatusOutboxWriter outboxWriter;

    private StationLivenessService service;

    @BeforeEach
    void setUp() {
        service = new StationLivenessService(
                stationReader,
                stationWriter,
                outboxWriter
        );
    }

    @Test
    void shouldMarkStaleOnlineStationOfflineWithPositiveStatusSequence() {
        var now = Instant.parse("2026-09-07T16:00:00Z");
        var lastSeenAt = Instant.parse("2026-09-07T15:45:00Z");

        var station = new ChargingStation(
                "STATION-003",
                "Galle Central",
                StationStatus.ONLINE,
                lastSeenAt,
                "org-1",
                "site-1",
                9L,
                3L
        );

        when(stationReader.findAll()).thenReturn(List.of(station));
        when(stationReader.findByIdForUpdate("STATION-003")).thenReturn(Optional.of(station));

        var count = service.markStaleStationsOffline(now, Duration.ofMinutes(10));

        assertThat(count).isEqualTo(1);

        verify(stationWriter).save(
                new ChargingStation(
                        "STATION-003",
                        "Galle Central",
                        StationStatus.OFFLINE,
                        lastSeenAt,
                        "org-1",
                        "site-1",
                        9L,
                        4L
                )
        );

        ArgumentCaptor<StationStatusChangedEvent> eventCaptor =
                ArgumentCaptor.forClass(StationStatusChangedEvent.class);
        verify(outboxWriter).save(eventCaptor.capture(), eq(now));
        assertThat(eventCaptor.getValue().sequenceNumber()).isEqualTo(4L);
        assertThat(eventCaptor.getValue().stationId()).isEqualTo("STATION-003");
        assertThat(eventCaptor.getValue().previousStatus()).isEqualTo("ONLINE");
        assertThat(eventCaptor.getValue().currentStatus()).isEqualTo("OFFLINE");
    }

    @Test
    void shouldKeepRecentlySeenStationOnline() {
        var now = Instant.parse("2026-09-07T16:00:00Z");

        var station = new ChargingStation(
                "STATION-003",
                "Galle Central",
                StationStatus.ONLINE,
                Instant.parse("2026-09-07T15:55:00Z")
        );

        when(stationReader.findAll()).thenReturn(List.of(station));

        var count = service.markStaleStationsOffline(now, Duration.ofMinutes(10));

        assertThat(count).isZero();
        verify(stationWriter, never()).save(org.mockito.ArgumentMatchers.any());
        verify(stationReader, never()).findByIdForUpdate(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void shouldIgnoreAlreadyOfflineStation() {
        var now = Instant.parse("2026-09-07T16:00:00Z");

        var station = new ChargingStation(
                "STATION-003",
                "Galle Central",
                StationStatus.OFFLINE,
                Instant.parse("2026-09-07T15:00:00Z")
        );

        when(stationReader.findAll()).thenReturn(List.of(station));

        var count = service.markStaleStationsOffline(now, Duration.ofMinutes(10));

        assertThat(count).isZero();
        verify(stationWriter, never()).save(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void shouldMarkOnlineStationWithoutLastSeenOfflinePreservingGeneration() {
        var station = new ChargingStation(
                "STATION-001",
                "Station 001",
                StationStatus.ONLINE,
                null,
                null,
                null,
                2L,
                0L
        );

        when(stationReader.findAll()).thenReturn(List.of(station));
        when(stationReader.findByIdForUpdate("STATION-001")).thenReturn(Optional.of(station));

        var now = Instant.parse("2026-09-07T16:00:00Z");
        var count = service.markStaleStationsOffline(now, Duration.ofMinutes(10));

        assertThat(count).isEqualTo(1);

        verify(stationWriter).save(
                new ChargingStation(
                        "STATION-001",
                        "Station 001",
                        StationStatus.OFFLINE,
                        null,
                        null,
                        null,
                        2L,
                        1L
                )
        );

        ArgumentCaptor<StationStatusChangedEvent> eventCaptor =
                ArgumentCaptor.forClass(StationStatusChangedEvent.class);
        verify(outboxWriter).save(eventCaptor.capture(), eq(now));
        assertThat(eventCaptor.getValue().sequenceNumber()).isEqualTo(1L);
    }

    @Test
    void shouldSkipWhenLockedRowNoLongerStale() {
        var now = Instant.parse("2026-09-07T16:00:00Z");
        var staleSnapshot = new ChargingStation(
                "STATION-003",
                "Galle Central",
                StationStatus.ONLINE,
                Instant.parse("2026-09-07T15:45:00Z"),
                "org-1",
                "site-1",
                1L,
                1L
        );
        var refreshed = new ChargingStation(
                "STATION-003",
                "Galle Central",
                StationStatus.ONLINE,
                Instant.parse("2026-09-07T15:59:00Z"),
                "org-1",
                "site-1",
                1L,
                2L
        );

        when(stationReader.findAll()).thenReturn(List.of(staleSnapshot));
        when(stationReader.findByIdForUpdate("STATION-003")).thenReturn(Optional.of(refreshed));

        var count = service.markStaleStationsOffline(now, Duration.ofMinutes(10));

        assertThat(count).isZero();
        verify(stationWriter, never()).save(org.mockito.ArgumentMatchers.any());
        verify(outboxWriter, never()).save(org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any());
    }
}
