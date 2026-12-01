package com.voltgrid.station.application;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Component;

/**
 * Allocates positive OCPP remoteStartId values from a durable per-station counter.
 * Concurrent callers serialize on the station row via {@code INSERT ... ON CONFLICT}.
 */
@Component
public class StationRemoteStartIdAllocator {

    @PersistenceContext
    private EntityManager entityManager;

    public int allocateNext(String stationId) {
        if (stationId == null || stationId.isBlank()) {
            throw new IllegalArgumentException("stationId is required for remoteStartId allocation");
        }
        Number issued = (Number) entityManager.createNativeQuery("""
                INSERT INTO station_remote_start_id_counters (station_id, next_value, updated_at)
                VALUES (?1, 1, now())
                ON CONFLICT (station_id) DO UPDATE
                SET next_value = station_remote_start_id_counters.next_value + 1,
                    updated_at = now()
                RETURNING next_value
                """)
                .setParameter(1, stationId)
                .getSingleResult();
        long value = issued.longValue();
        if (value <= 0 || value > Integer.MAX_VALUE) {
            throw new IllegalStateException(
                    "remoteStartId counter exhausted or invalid for station " + stationId + ": " + value);
        }
        return (int) value;
    }

    /**
     * Ensures the next auto-allocated id is strictly greater than {@code issuedId}.
     * Call after a caller-supplied remoteStartId is accepted so random/manual ids do not
     * collide with later allocator output.
     */
    public void ensureAtLeast(String stationId, int issuedId) {
        if (stationId == null || stationId.isBlank()) {
            throw new IllegalArgumentException("stationId is required for remoteStartId allocation");
        }
        if (issuedId <= 0) {
            throw new IllegalArgumentException("issuedId must be positive: " + issuedId);
        }
        entityManager.createNativeQuery("""
                INSERT INTO station_remote_start_id_counters (station_id, next_value, updated_at)
                VALUES (?1, ?2, now())
                ON CONFLICT (station_id) DO UPDATE
                SET next_value = GREATEST(station_remote_start_id_counters.next_value, EXCLUDED.next_value),
                    updated_at = now()
                """)
                .setParameter(1, stationId)
                .setParameter(2, issuedId)
                .executeUpdate();
    }
}
