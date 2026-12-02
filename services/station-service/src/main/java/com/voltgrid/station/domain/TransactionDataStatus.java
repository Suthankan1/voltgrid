package com.voltgrid.station.domain;

public enum TransactionDataStatus {
    IN_PROGRESS,
    COMPLETE,
    INCOMPLETE,
    /**
     * Missing-sequence enumeration was truncated at the safe bound; the gap is too large
     * to claim COMPLETE or a precise INCOMPLETE missing list.
     */
    UNBOUNDED_SEQUENCE_GAP,
    UNKNOWN
}