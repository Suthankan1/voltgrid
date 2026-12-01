package com.voltgrid.station.application.partner;

import com.voltgrid.station.domain.partner.PartnerApiClient;
import com.voltgrid.station.domain.partner.PartnerWebhookSubscription;

import java.util.List;
import java.util.Optional;

public interface PartnerApiStore {

    PartnerApiClient saveClient(PartnerApiClient client);

    Optional<PartnerApiClient> findClient(String id);

    Optional<PartnerApiClient> findByKeyFingerprint(String fingerprintSha256);

    List<PartnerApiClient> listClients(String organizationId);

    PartnerWebhookSubscription saveWebhook(PartnerWebhookSubscription subscription);

    Optional<PartnerWebhookSubscription> findWebhook(String id);

    List<PartnerWebhookSubscription> listWebhooks(String organizationId);

    boolean claimIdempotencyKey(String organizationId, String idempotencyKey);
}
