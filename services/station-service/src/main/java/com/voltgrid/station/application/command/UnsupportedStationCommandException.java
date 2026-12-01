package com.voltgrid.station.application.command;

/**
 * Thrown when a product remote-ops command is denied by capability policy (OPS-01).
 */
public class UnsupportedStationCommandException extends RuntimeException {

    public UnsupportedStationCommandException(String message) {
        super(message);
    }
}
