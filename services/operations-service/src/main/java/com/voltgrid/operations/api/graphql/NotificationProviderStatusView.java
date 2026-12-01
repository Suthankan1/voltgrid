package com.voltgrid.operations.api.graphql;

import com.voltgrid.operations.application.notification.NotificationDispatchService;

public record NotificationProviderStatusView(
        String paidProviderMode,
        boolean paidProviderEnabled,
        boolean remoteDeliveryClaimAllowed
) {
    public static NotificationProviderStatusView current() {
        return new NotificationProviderStatusView(
                NotificationDispatchService.PAID_PROVIDER_MODE.name(),
                false,
                false
        );
    }
}
