package com.voltgrid.station.infrastructure.persistence.jpa;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ProviderWebhookInboxJpaRepository extends JpaRepository<ProviderWebhookInboxEntity, String> {

    Optional<ProviderWebhookInboxEntity> findByProviderCodeAndProviderEventId(
            String providerCode,
            String providerEventId
    );
}
