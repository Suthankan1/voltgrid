package com.voltgrid.station.application.fleet;

import com.voltgrid.station.domain.fleet.FleetFinanceViewMode;

public class FleetFinanceDisabledException extends RuntimeException {

    private final FleetFinanceViewMode mode;

    public FleetFinanceDisabledException(FleetFinanceViewMode mode) {
        super("Fleet finance views are " + mode.name() + "; corporate billing not authorized");
        this.mode = mode;
    }

    public FleetFinanceViewMode mode() {
        return mode;
    }
}
