package com.voltgrid.station.application.settlement;

import com.voltgrid.station.domain.settlement.RoamingExportMode;

public class RoamingExportDisabledException extends RuntimeException {

    private final RoamingExportMode mode;

    public RoamingExportDisabledException(RoamingExportMode mode) {
        super("Roaming partner settlement export is " + mode.name());
        this.mode = mode;
    }

    public RoamingExportMode mode() {
        return mode;
    }
}
