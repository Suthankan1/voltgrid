package com.voltgrid.station.domain.session;

/**
 * Live session must never claim confirmed payment/settlement while licensed capture is disabled.
 */
public enum LiveSessionPaymentDisplayMode {
    DISABLED
}
