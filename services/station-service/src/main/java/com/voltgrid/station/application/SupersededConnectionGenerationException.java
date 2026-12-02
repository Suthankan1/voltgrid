package com.voltgrid.station.application;

/**
 * Fail-closed signal when an OCPP frame's connection generation no longer matches
 * the durable station row (peer reconnect won the race after the pre-process check).
 */
public class SupersededConnectionGenerationException extends RuntimeException {

    private final String stationId;
    private final long expectedGeneration;
    private final long activeGeneration;

    public SupersededConnectionGenerationException(
            String stationId,
            long expectedGeneration,
            long activeGeneration
    ) {
        super("Station " + stationId
                + " connection generation " + expectedGeneration
                + " superseded by " + activeGeneration);
        this.stationId = stationId;
        this.expectedGeneration = expectedGeneration;
        this.activeGeneration = activeGeneration;
    }

    public String stationId() {
        return stationId;
    }

    public long expectedGeneration() {
        return expectedGeneration;
    }

    public long activeGeneration() {
        return activeGeneration;
    }
}
