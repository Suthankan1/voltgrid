package com.voltgrid.operations.application;

import java.time.Instant;

/** Last timestamp and ID returned by a time-ordered Operations connection. */
public record CollectionPosition(Instant timestamp, String id) {
    public boolean isFollowedByDescendingTime(Instant candidateTime, String candidateId) {
        return candidateTime.isBefore(timestamp) || (candidateTime.equals(timestamp) && candidateId.compareTo(id) > 0);
    }

    public boolean isFollowedByAscendingTime(Instant candidateTime, String candidateId) {
        return candidateTime.isAfter(timestamp) || (candidateTime.equals(timestamp) && candidateId.compareTo(id) > 0);
    }
}
