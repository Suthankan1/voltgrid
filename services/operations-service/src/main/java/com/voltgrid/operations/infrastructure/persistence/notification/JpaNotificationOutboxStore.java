package com.voltgrid.operations.infrastructure.persistence.notification;

import com.voltgrid.operations.application.CollectionPosition;
import com.voltgrid.operations.application.notification.NotificationOutboxStore;
import com.voltgrid.operations.domain.notification.NotificationChannel;
import com.voltgrid.operations.domain.notification.NotificationDeliveryStatus;
import com.voltgrid.operations.domain.notification.NotificationEventType;
import com.voltgrid.operations.domain.notification.NotificationOutboxEntry;
import org.springframework.data.domain.Limit;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

/**
 * Durable OPS-03 notification outbox on Flyway V9. SENT_LOCAL is sandbox capture only.
 */
@Component
public class JpaNotificationOutboxStore implements NotificationOutboxStore {

    private final NotificationOutboxJpaRepository repository;

    public JpaNotificationOutboxStore(NotificationOutboxJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<NotificationOutboxEntry> findByIdempotencyKey(String organizationId, String idempotencyKey) {
        return repository.findByOrganizationIdAndIdempotencyKey(organizationId, idempotencyKey)
                .map(JpaNotificationOutboxStore::toDomain);
    }

    @Override
    @Transactional
    public void saveNew(NotificationOutboxEntry entry) {
        if (repository.existsById(entry.id())) {
            throw new IllegalStateException("outbox entry already exists: " + entry.id());
        }
        try {
            repository.saveAndFlush(fromDomain(entry));
        } catch (DataIntegrityViolationException conflict) {
            throw new IllegalStateException("duplicate idempotency key", conflict);
        }
    }

    @Override
    @Transactional
    public void update(NotificationOutboxEntry entry) {
        NotificationOutboxEntity entity = repository.findById(entry.id())
                .orElseThrow(() -> new IllegalStateException("missing outbox entry " + entry.id()));
        entity.applyUpdate(
                entry.status().name(),
                entry.attemptCount(),
                entry.lastError(),
                entry.updatedAt()
        );
        repository.saveAndFlush(entity);
    }

    @Override
    @Transactional(readOnly = true)
    public List<NotificationOutboxEntry> listPage(String organizationId, CollectionPosition after, int limit) {
        var rows = after == null
                ? repository.findByOrganizationIdOrderByCreatedAtDescIdAsc(organizationId, Limit.of(limit))
                : repository.findPageAfter(organizationId, after.timestamp(), after.id(), limit);
        return rows.stream()
                .map(JpaNotificationOutboxStore::toDomain)
                .toList();
    }

    private static NotificationOutboxEntry toDomain(NotificationOutboxEntity entity) {
        return new NotificationOutboxEntry(
                entity.getId(),
                entity.getOrganizationId(),
                entity.getRecipientSubjectId(),
                NotificationChannel.valueOf(entity.getChannel()),
                NotificationEventType.valueOf(entity.getEventType()),
                entity.getIdempotencyKey(),
                entity.getLocale(),
                entity.getTemplateKey(),
                entity.getPayloadRedacted(),
                NotificationDeliveryStatus.valueOf(entity.getStatus()),
                entity.getAttemptCount(),
                entity.getLastError(),
                entity.getCreatedAt(),
                entity.getUpdatedAt()
        );
    }

    private static NotificationOutboxEntity fromDomain(NotificationOutboxEntry entry) {
        return new NotificationOutboxEntity(
                entry.id(),
                entry.organizationId(),
                entry.recipientSubjectId(),
                entry.channel().name(),
                entry.eventType().name(),
                entry.idempotencyKey(),
                entry.locale(),
                entry.templateKey(),
                entry.payloadRedacted(),
                entry.status().name(),
                entry.attemptCount(),
                entry.lastError(),
                entry.createdAt(),
                entry.updatedAt()
        );
    }
}
