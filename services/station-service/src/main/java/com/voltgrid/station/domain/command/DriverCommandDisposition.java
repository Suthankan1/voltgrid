package com.voltgrid.station.domain.command;

/**
 * Truthful driver start/stop decision without implying hardware observation.
 * ACCEPTED_FOR_DISPATCH is reserved for a future enabled mode and must not occur while
 * {@link LiveHardwareDispatchMode#DISABLED}.
 */
public enum DriverCommandDisposition {
    DENIED_LIVE_HARDWARE_DISABLED,
    DENIED_INVALID_TARGET,
    DENIED_MISSING_OWNERSHIP,
    DENIED_MISSING_IDEMPOTENCY_KEY,
    DENIED_UNSUPPORTED_CAPABILITY,
    DENIED_STALE_OR_UNKNOWN_STATUS,
    DENIED_NOT_DEFINITIVELY_AVAILABLE,
    DENIED_FOREIGN_OR_MISSING_SESSION,
    ACCEPTED_FOR_DISPATCH
}
