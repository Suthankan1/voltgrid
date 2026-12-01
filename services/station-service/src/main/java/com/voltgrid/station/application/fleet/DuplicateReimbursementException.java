package com.voltgrid.station.application.fleet;

public class DuplicateReimbursementException extends RuntimeException {

    public DuplicateReimbursementException(String message) {
        super(message);
    }

    public DuplicateReimbursementException(String message, Throwable cause) {
        super(message, cause);
    }
}
