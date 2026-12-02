package com.voltgrid.station.domain.command;

/**
 * OCPP/hardware dispatch mode for driver remote start/stop (DRV-04).
 *
 * <p>{@link #DISABLED} is the production default — no outbox / WebSocket CALL.
 * {@link #SIMULATOR} allows sandbox dispatch onto the OPS-01 durable command path
 * (synthetic OCPP / lab harness only). There is no LIVE / physical-hardware value.
 */
public enum LiveHardwareDispatchMode {
    DISABLED,
    SIMULATOR
}
