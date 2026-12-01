package com.voltgrid.station.application.vehicle;

public class VehicleAccessDeniedException extends RuntimeException {

    public VehicleAccessDeniedException(String message) {
        super(message);
    }
}
