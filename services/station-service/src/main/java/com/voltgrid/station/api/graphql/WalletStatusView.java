package com.voltgrid.station.api.graphql;

import com.voltgrid.station.application.wallet.WalletService;
import com.voltgrid.station.domain.wallet.WalletLiveMode;

public record WalletStatusView(
        String liveMode,
        boolean liveMoneyMovementAllowed,
        boolean sandboxLedgerAllowed
) {
    public static WalletStatusView current() {
        WalletLiveMode mode = WalletService.LIVE_MODE;
        return new WalletStatusView(
                mode.name(),
                mode != WalletLiveMode.DISABLED,
                true
        );
    }
}
