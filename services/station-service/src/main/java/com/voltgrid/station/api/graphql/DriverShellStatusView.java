package com.voltgrid.station.api.graphql;

/**
 * DRV-01 driver shell capability gates. All live/payment/map/offline-finance gates stay false.
 */
public record DriverShellStatusView(
        boolean liveRemoteStartStop,
        boolean licensedPaymentCapture,
        boolean licensedMapTiles,
        boolean offlineSensitiveFinancialCache,
        boolean nativeTranslationReviewComplete,
        boolean chargerOfflineAuthorization,
        boolean universalOfflineStart,
        boolean shellRoutesDocumented
) {
    public static DriverShellStatusView current() {
        return new DriverShellStatusView(
                false,
                false,
                false,
                false,
                false,
                false,
                false,
                true
        );
    }
}
