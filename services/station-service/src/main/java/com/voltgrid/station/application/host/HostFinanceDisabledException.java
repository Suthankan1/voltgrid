package com.voltgrid.station.application.host;

import com.voltgrid.station.domain.host.HostFinanceViewMode;

public class HostFinanceDisabledException extends RuntimeException {

    private final HostFinanceViewMode mode;

    public HostFinanceDisabledException(HostFinanceViewMode mode) {
        super("Host finance views are " + mode.name() + "; reconciled settlement release not authorized");
        this.mode = mode;
    }

    public HostFinanceViewMode mode() {
        return mode;
    }
}
