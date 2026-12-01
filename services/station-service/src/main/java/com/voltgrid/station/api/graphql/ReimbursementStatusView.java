package com.voltgrid.station.api.graphql;

import com.voltgrid.station.application.fleet.ReimbursementService;
import com.voltgrid.station.domain.fleet.ReimbursementPayoutMode;

public record ReimbursementStatusView(
        String payoutMode,
        boolean payoutEnabled,
        boolean accountingExportAllowed
) {
    public static ReimbursementStatusView current() {
        ReimbursementPayoutMode mode = ReimbursementService.PAYOUT_MODE;
        return new ReimbursementStatusView(
                mode.name(),
                mode != ReimbursementPayoutMode.DISABLED,
                true
        );
    }
}
