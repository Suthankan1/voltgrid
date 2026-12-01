package com.voltgrid.station.infrastructure.persistence.jpa;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PartnerWebhookSubscriptionJpaRepository
        extends JpaRepository<PartnerWebhookSubscriptionEntity, String> {

    List<PartnerWebhookSubscriptionEntity> findByOrganizationIdOrderByCreatedAtAsc(String organizationId);
}
