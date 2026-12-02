package com.voltgrid.station.application;

/**
 * INT-04: production Plug & Charge activation stays DISABLED.
 */
public class PlugAndChargeActivationDisabledException extends RuntimeException {

    public PlugAndChargeActivationDisabledException(String message) {
        super(message);
    }
}
