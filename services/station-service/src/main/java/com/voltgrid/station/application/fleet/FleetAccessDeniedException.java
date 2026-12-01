package com.voltgrid.station.application.fleet;

public class FleetAccessDeniedException extends RuntimeException {

    public FleetAccessDeniedException(String message) {
        super(message);
    }
}
