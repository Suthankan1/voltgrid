package com.voltgrid.station.application;

import com.voltgrid.station.domain.ChargingStation;
import com.voltgrid.station.domain.StationStatus;
import com.voltgrid.station.messaging.event.StationStatusChangedEvent;
import com.voltgrid.station.messaging.outbox.StationStatusOutboxWriter;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

@Service
public class StationLivenessService {

    private final StationReader stationReader;
    private final StationWriter stationWriter;
    private final StationStatusOutboxWriter outboxWriter;

    public StationLivenessService(
            StationReader stationReader,
            StationWriter stationWriter,
            StationStatusOutboxWriter outboxWriter
    ) {
        this.stationReader = stationReader;
        this.stationWriter = stationWriter;
        this.outboxWriter = outboxWriter;
    }

    @Transactional
    public int markStaleStationsOffline(
            Instant now,
            Duration staleAfter
    ) {
        var cutoff = now.minus(staleAfter);

        var staleIds = stationReader.findAll()
                .stream()
                .filter(station -> station.status() == StationStatus.ONLINE)
                .filter(station ->
                        station.lastSeenAt() == null
                                || !station.lastSeenAt().isAfter(cutoff)
                )
                .map(ChargingStation::id)
                .toList();

        int marked = 0;
        for (String stationId : staleIds) {
            var locked = stationReader.findByIdForUpdate(stationId).orElse(null);
            if (locked == null) {
                continue;
            }
            // Re-check under row lock — peer reconnect may have refreshed the station.
            if (locked.status() != StationStatus.ONLINE) {
                continue;
            }
            if (locked.lastSeenAt() != null && locked.lastSeenAt().isAfter(cutoff)) {
                continue;
            }

            long newSequence = locked.statusSequenceNumber() + 1;
            stationWriter.save(
                    new ChargingStation(
                            locked.id(),
                            locked.name(),
                            StationStatus.OFFLINE,
                            locked.lastSeenAt(),
                            locked.organizationId(),
                            locked.siteId(),
                            locked.connectionGeneration(),
                            newSequence
                    )
            );
            outboxWriter.save(
                    new StationStatusChangedEvent(
                            UUID.randomUUID(),
                            locked.id(),
                            StationStatus.ONLINE.name(),
                            StationStatus.OFFLINE.name(),
                            now,
                            locked.organizationId(),
                            newSequence
                    ),
                    now
            );
            marked++;
        }

        return marked;
    }
}
