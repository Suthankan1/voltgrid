package com.voltgrid.station.domain.routing;

public enum RoutePlanStatus {
    REJECTED_NO_CONSENT,
    REJECTED_INCOMPATIBLE,
    REJECTED_NO_COVERAGE,
    REJECTED_PROVIDER_DISABLED,
    PLANNED_SYNTHETIC,
    FAILED_PROVIDER
}
