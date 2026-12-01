package com.voltgrid.station.application.load;

public class SiteImportLimitExceededException extends RuntimeException {

    public SiteImportLimitExceededException(String message) {
        super(message);
    }
}
