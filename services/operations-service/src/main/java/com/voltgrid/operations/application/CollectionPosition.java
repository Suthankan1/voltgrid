package com.voltgrid.operations.application;

import java.time.Instant;

/** Boundary for a collection ordered by descending timestamp and ascending ID. */
public record CollectionPosition(Instant timestamp, String id) {
    public boolean isFollowedBy(Instant candidateTime, String candidateId) {
        return candidateTime.isBefore(timestamp) || (candidateTime.equals(timestamp) && candidateId.compareTo(id) > 0);
    }
}
