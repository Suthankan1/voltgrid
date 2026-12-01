package com.voltgrid.station.domain.reservation;

public enum ReservationStatus {
    REQUESTED,
    PENDING,
    CONFIRMED,
    REJECTED,
    EXPIRED,
    CANCELED,
    NO_SHOW,
    UNCERTAIN
}
