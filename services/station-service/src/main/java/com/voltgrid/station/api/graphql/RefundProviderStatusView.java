package com.voltgrid.station.api.graphql;

import com.voltgrid.station.domain.refund.ProviderPayoutStatus;

public record RefundProviderStatusView(
        String providerPayoutStatus,
        boolean providerPayoutEnabled
) {
    public static RefundProviderStatusView current() {
        return new RefundProviderStatusView(
                ProviderPayoutStatus.DISABLED.name(),
                false
        );
    }
}
