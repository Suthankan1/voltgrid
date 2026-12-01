package com.voltgrid.station.api.graphql;

/**
 * HOST-01 finance view payload. Not returned while financeViewMode is DISABLED.
 */
public record HostFinanceView(String mode, boolean enabled) {}
