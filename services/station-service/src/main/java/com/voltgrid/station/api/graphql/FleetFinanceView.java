package com.voltgrid.station.api.graphql;

/**
 * FLT-01 finance view payload. Not returned while financeViewMode is DISABLED.
 */
public record FleetFinanceView(String mode, boolean enabled) {}
