package com.voltgrid.station.infrastructure.persistence.jpa;

import com.voltgrid.station.application.wallet.WalletStore;
import com.voltgrid.station.domain.wallet.WalletAccount;
import com.voltgrid.station.domain.wallet.WalletAccountStatus;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/**
 * Durable PAY-04 wallet store on Flyway V53 {@code wallet_accounts}.
 * Live money movement remains {@code WalletLiveMode.DISABLED}.
 */
@Component
public class JpaWalletStore implements WalletStore {

    private final WalletAccountJpaRepository repository;

    public JpaWalletStore(WalletAccountJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    @Transactional
    public WalletAccount save(WalletAccount account) {
        Optional<WalletAccountEntity> existing = repository.findById(account.id());
        if (existing.isPresent()) {
            WalletAccountEntity entity = existing.get();
            entity.replaceMutableState(
                    account.availableBalanceLkr(),
                    account.heldBalanceLkr(),
                    account.status().name(),
                    account.liveMoneyMovementAuthorized(),
                    account.note(),
                    account.version(),
                    account.updatedAt()
            );
            return toDomain(repository.saveAndFlush(entity));
        }
        return toDomain(repository.saveAndFlush(fromDomain(account)));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<WalletAccount> findById(String id) {
        return repository.findById(id).map(JpaWalletStore::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<WalletAccount> findByOwner(String organizationId, String ownerSubjectId) {
        return repository.findByOrganizationIdAndOwnerSubjectId(organizationId, ownerSubjectId)
                .map(JpaWalletStore::toDomain);
    }

    private static WalletAccount toDomain(WalletAccountEntity entity) {
        return new WalletAccount(
                entity.getId(),
                entity.getOrganizationId(),
                entity.getOwnerSubjectId(),
                entity.getAvailableBalanceLkr(),
                entity.getHeldBalanceLkr(),
                WalletAccountStatus.valueOf(entity.getStatus()),
                entity.isLiveMoneyMovementAuthorized(),
                entity.getNote(),
                entity.getVersion(),
                entity.getCreatedAt(),
                entity.getUpdatedAt()
        );
    }

    private static WalletAccountEntity fromDomain(WalletAccount account) {
        return new WalletAccountEntity(
                account.id(),
                account.organizationId(),
                account.ownerSubjectId(),
                account.availableBalanceLkr(),
                account.heldBalanceLkr(),
                account.status().name(),
                account.liveMoneyMovementAuthorized(),
                account.note(),
                account.version(),
                account.createdAt(),
                account.updatedAt()
        );
    }
}
