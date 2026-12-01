package com.voltgrid.station.application.wallet;

import com.voltgrid.station.domain.wallet.WalletAccount;

import java.util.Optional;

public interface WalletStore {

    WalletAccount save(WalletAccount account);

    Optional<WalletAccount> findById(String id);

    Optional<WalletAccount> findByOwner(String organizationId, String ownerSubjectId);
}
