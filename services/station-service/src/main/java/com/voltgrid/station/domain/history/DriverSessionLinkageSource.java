package com.voltgrid.station.domain.history;

/**
 * How driver ownership was bound to a session. Immutable after insert (DRV-06).
 */
public enum DriverSessionLinkageSource {
    AUTHORIZATION_ACCEPT,
    REMOTE_START_ACCEPT,
    MANUAL_OPERATOR_LINK
}
