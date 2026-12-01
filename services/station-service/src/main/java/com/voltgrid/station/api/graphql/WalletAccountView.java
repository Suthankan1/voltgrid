package com.voltgrid.station.api.graphql;

import com.voltgrid.station.domain.wallet.WalletAccount;
import com.voltgrid.station.domain.wallet.WalletAccountStatus;

public record WalletAccountView(
        String id,
        String organizationId,
        String ownerSubjectId,
        String availableBalanceLkr,
        String heldBalanceLkr,
        WalletAccountStatus status,
        boolean liveMoneyMovementAuthorized,
        String note,
        int version,
        String createdAt,
        String updatedAt
) {
    public static WalletAccountView from(WalletAccount account) {
        return new WalletAccountView(
                account.id(),
                account.organizationId(),
                account.ownerSubjectId(),
                account.availableBalanceLkr().toPlainString(),
                account.heldBalanceLkr().toPlainString(),
                account.status(),
                account.liveMoneyMovementAuthorized(),
                account.note(),
                account.version(),
                account.createdAt().toString(),
                account.updatedAt().toString()
        );
    }
}
