package com.voltgrid.station.application;

public class InvalidPageSizeException extends RuntimeException {

    public InvalidPageSizeException(int minimum, int maximum) {
        super("Page size must be between " + minimum + " and " + maximum);
    }
}
