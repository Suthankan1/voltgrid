package com.voltgrid.station.application.fleet;

public class InsufficientAllowanceException extends RuntimeException {

    private final long availableMinor;
    private final long requestedMinor;

    public InsufficientAllowanceException(long availableMinor, long requestedMinor) {
        super("Insufficient allowance: available=" + availableMinor + " requested=" + requestedMinor);
        this.availableMinor = availableMinor;
        this.requestedMinor = requestedMinor;
    }

    public long availableMinor() {
        return availableMinor;
    }

    public long requestedMinor() {
        return requestedMinor;
    }
}
