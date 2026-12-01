package com.voltgrid.station.application.waitlist;

public class DuplicateWaitlistException extends RuntimeException {

    public DuplicateWaitlistException(String message) {
        super(message);
    }
}
