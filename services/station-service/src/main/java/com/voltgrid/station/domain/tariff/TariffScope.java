package com.voltgrid.station.domain.tariff;

/** Scope precedence for selection: EVSE > SITE > ORGANIZATION. */
public enum TariffScope {
    ORGANIZATION,
    SITE,
    EVSE
}
