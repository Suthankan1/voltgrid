package com.voltgrid.station.infrastructure.persistence.jpa;

import com.voltgrid.station.application.partner.PartnerApiStore;
import com.voltgrid.station.domain.partner.PartnerApiClient;
import com.voltgrid.station.domain.partner.PartnerClientStatus;
import com.voltgrid.station.domain.partner.PartnerWebhookStatus;
import com.voltgrid.station.domain.partner.PartnerWebhookSubscription;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Durable INT-03 partner API store on Flyway V50 tables.
 * Live partner traffic/delivery remains {@code PartnerApiActivationMode.DISABLED}.
 */
@Component
public class JpaPartnerApiStore implements PartnerApiStore {

    private final PartnerApiClientJpaRepository clientRepository;
    private final PartnerWebhookSubscriptionJpaRepository webhookRepository;
    private final PartnerApiIdempotencyKeyJpaRepository idempotencyRepository;

    public JpaPartnerApiStore(
            PartnerApiClientJpaRepository clientRepository,
            PartnerWebhookSubscriptionJpaRepository webhookRepository,
            PartnerApiIdempotencyKeyJpaRepository idempotencyRepository
    ) {
        this.clientRepository = clientRepository;
        this.webhookRepository = webhookRepository;
        this.idempotencyRepository = idempotencyRepository;
    }

    @Override
    @Transactional
    public PartnerApiClient saveClient(PartnerApiClient client) {
        Optional<PartnerApiClientEntity> existing = clientRepository.findById(client.id());
        if (existing.isPresent()) {
            PartnerApiClientEntity entity = existing.get();
            entity.replaceMutableState(
                    client.clientKeyId(),
                    client.keyFingerprintSha256(),
                    encodeCsv(client.scopes()),
                    client.quotaPerMinute(),
                    client.status().name(),
                    client.liveTrafficAuthorized(),
                    client.note(),
                    client.version(),
                    client.updatedAt()
            );
            return toClient(clientRepository.saveAndFlush(entity));
        }
        return toClient(clientRepository.saveAndFlush(fromClient(client)));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<PartnerApiClient> findClient(String id) {
        return clientRepository.findById(id).map(JpaPartnerApiStore::toClient);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<PartnerApiClient> findByKeyFingerprint(String fingerprintSha256) {
        return clientRepository.findByKeyFingerprintSha256(fingerprintSha256)
                .map(JpaPartnerApiStore::toClient);
    }

    @Override
    @Transactional(readOnly = true)
    public List<PartnerApiClient> listClients(String organizationId) {
        return clientRepository.findByOrganizationIdOrderByCreatedAtAsc(organizationId).stream()
                .map(JpaPartnerApiStore::toClient)
                .toList();
    }

    @Override
    @Transactional
    public PartnerWebhookSubscription saveWebhook(PartnerWebhookSubscription subscription) {
        Optional<PartnerWebhookSubscriptionEntity> existing = webhookRepository.findById(subscription.id());
        if (existing.isPresent()) {
            PartnerWebhookSubscriptionEntity entity = existing.get();
            entity.replaceMutableState(
                    subscription.targetUrl(),
                    subscription.signingSecretFingerprintSha256(),
                    encodeCsv(subscription.eventTypes()),
                    subscription.status().name(),
                    subscription.liveDeliveryAuthorized(),
                    subscription.note(),
                    subscription.version(),
                    subscription.updatedAt()
            );
            return toWebhook(webhookRepository.saveAndFlush(entity));
        }
        return toWebhook(webhookRepository.saveAndFlush(fromWebhook(subscription)));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<PartnerWebhookSubscription> findWebhook(String id) {
        return webhookRepository.findById(id).map(JpaPartnerApiStore::toWebhook);
    }

    @Override
    @Transactional(readOnly = true)
    public List<PartnerWebhookSubscription> listWebhooks(String organizationId) {
        return webhookRepository.findByOrganizationIdOrderByCreatedAtAsc(organizationId).stream()
                .map(JpaPartnerApiStore::toWebhook)
                .toList();
    }

    @Override
    @Transactional
    public boolean claimIdempotencyKey(String organizationId, String idempotencyKey) {
        PartnerApiIdempotencyKeyEntity.Pk pk = new PartnerApiIdempotencyKeyEntity.Pk(
                organizationId,
                idempotencyKey
        );
        if (idempotencyRepository.existsById(pk)) {
            return false;
        }
        try {
            idempotencyRepository.saveAndFlush(new PartnerApiIdempotencyKeyEntity(
                    organizationId,
                    idempotencyKey,
                    Instant.now()
            ));
            return true;
        } catch (DataIntegrityViolationException conflict) {
            return false;
        }
    }

    private static PartnerApiClient toClient(PartnerApiClientEntity entity) {
        return new PartnerApiClient(
                entity.getId(),
                entity.getOrganizationId(),
                entity.getClientKeyId(),
                entity.getKeyFingerprintSha256(),
                decodeCsv(entity.getScopes()),
                entity.getQuotaPerMinute(),
                PartnerClientStatus.valueOf(entity.getStatus()),
                entity.isLiveTrafficAuthorized(),
                entity.getNote(),
                entity.getVersion(),
                entity.getCreatedAt(),
                entity.getUpdatedAt()
        );
    }

    private static PartnerApiClientEntity fromClient(PartnerApiClient client) {
        return new PartnerApiClientEntity(
                client.id(),
                client.organizationId(),
                client.clientKeyId(),
                client.keyFingerprintSha256(),
                encodeCsv(client.scopes()),
                client.quotaPerMinute(),
                client.status().name(),
                client.liveTrafficAuthorized(),
                client.note(),
                client.version(),
                client.createdAt(),
                client.updatedAt()
        );
    }

    private static PartnerWebhookSubscription toWebhook(PartnerWebhookSubscriptionEntity entity) {
        return new PartnerWebhookSubscription(
                entity.getId(),
                entity.getOrganizationId(),
                entity.getClientId(),
                entity.getTargetUrl(),
                entity.getSigningSecretFingerprintSha256(),
                decodeCsv(entity.getEventTypes()),
                PartnerWebhookStatus.valueOf(entity.getStatus()),
                entity.isLiveDeliveryAuthorized(),
                entity.getNote(),
                entity.getVersion(),
                entity.getCreatedAt(),
                entity.getUpdatedAt()
        );
    }

    private static PartnerWebhookSubscriptionEntity fromWebhook(PartnerWebhookSubscription subscription) {
        return new PartnerWebhookSubscriptionEntity(
                subscription.id(),
                subscription.organizationId(),
                subscription.clientId(),
                subscription.targetUrl(),
                subscription.signingSecretFingerprintSha256(),
                encodeCsv(subscription.eventTypes()),
                subscription.status().name(),
                subscription.liveDeliveryAuthorized(),
                subscription.note(),
                subscription.version(),
                subscription.createdAt(),
                subscription.updatedAt()
        );
    }

    private static String encodeCsv(Set<String> values) {
        return values.stream().sorted().collect(Collectors.joining(","));
    }

    private static Set<String> decodeCsv(String csv) {
        if (csv == null || csv.isBlank()) {
            return Set.of();
        }
        return Arrays.stream(csv.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }
}
