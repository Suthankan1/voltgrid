package com.voltgrid.station.application.partner;

import com.voltgrid.station.domain.partner.PartnerApiClient;
import com.voltgrid.station.domain.partner.PartnerWebhookSubscription;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/** Unit-test double; production uses {@code JpaPartnerApiStore}. */
public class InMemoryPartnerApiStore implements PartnerApiStore {

    private final Map<String, PartnerApiClient> clients = new ConcurrentHashMap<>();
    private final Map<String, PartnerWebhookSubscription> webhooks = new ConcurrentHashMap<>();
    private final Set<String> idempotencyKeys = ConcurrentHashMap.newKeySet();

    @Override
    public PartnerApiClient saveClient(PartnerApiClient client) {
        clients.put(client.id(), client);
        return client;
    }

    @Override
    public Optional<PartnerApiClient> findClient(String id) {
        return Optional.ofNullable(clients.get(id));
    }

    @Override
    public Optional<PartnerApiClient> findByKeyFingerprint(String fingerprintSha256) {
        return clients.values().stream()
                .filter(c -> c.keyFingerprintSha256().equals(fingerprintSha256))
                .findFirst();
    }

    @Override
    public List<PartnerApiClient> listClients(String organizationId) {
        List<PartnerApiClient> result = new ArrayList<>();
        for (PartnerApiClient client : clients.values()) {
            if (client.organizationId().equals(organizationId)) {
                result.add(client);
            }
        }
        result.sort(Comparator.comparing(PartnerApiClient::createdAt));
        return result;
    }

    @Override
    public PartnerWebhookSubscription saveWebhook(PartnerWebhookSubscription subscription) {
        webhooks.put(subscription.id(), subscription);
        return subscription;
    }

    @Override
    public Optional<PartnerWebhookSubscription> findWebhook(String id) {
        return Optional.ofNullable(webhooks.get(id));
    }

    @Override
    public List<PartnerWebhookSubscription> listWebhooks(String organizationId) {
        List<PartnerWebhookSubscription> result = new ArrayList<>();
        for (PartnerWebhookSubscription subscription : webhooks.values()) {
            if (subscription.organizationId().equals(organizationId)) {
                result.add(subscription);
            }
        }
        result.sort(Comparator.comparing(PartnerWebhookSubscription::createdAt));
        return result;
    }

    @Override
    public boolean claimIdempotencyKey(String organizationId, String idempotencyKey) {
        return idempotencyKeys.add(organizationId + ":" + idempotencyKey);
    }
}
