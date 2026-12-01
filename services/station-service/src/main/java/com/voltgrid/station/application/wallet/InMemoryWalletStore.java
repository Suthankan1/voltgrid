package com.voltgrid.station.application.wallet;

import com.voltgrid.station.domain.wallet.WalletAccount;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Unit-test / local-fixture store only. Production uses {@code JpaWalletStore}.
 */
public class InMemoryWalletStore implements WalletStore {

    private final Map<String, WalletAccount> byId = new ConcurrentHashMap<>();

    @Override
    public WalletAccount save(WalletAccount account) {
        byId.put(account.id(), account);
        return account;
    }

    @Override
    public Optional<WalletAccount> findById(String id) {
        return Optional.ofNullable(byId.get(id));
    }

    @Override
    public Optional<WalletAccount> findByOwner(String organizationId, String ownerSubjectId) {
        return byId.values().stream()
                .filter(a -> a.organizationId().equals(organizationId) && a.ownerSubjectId().equals(ownerSubjectId))
                .findFirst();
    }
}
