package com.voltgrid.station.domain.reservation;

/**
 * DRV-08: charger/OCPI-confirmed reservation stays disabled.
 * Local REQUESTED/PENDING must never be presented as a guaranteed hold.
 */
public enum ChargerConfirmedReservationMode {
    DISABLED
}
