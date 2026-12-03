package com.voltgrid.operations.application.notification;

import com.voltgrid.operations.application.CollectionPosition;
import com.voltgrid.operations.domain.notification.NotificationOutboxEntry;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Unit-test store only. Production wiring uses
 * {@link com.voltgrid.operations.infrastructure.persistence.notification.JpaNotificationOutboxStore}.
 */
public class InMemoryNotificationOutboxStore implements NotificationOutboxStore {

    private final Map<String, NotificationOutboxEntry> byId = new ConcurrentHashMap<>();
    private final Map<String, String> idempotencyIndex = new ConcurrentHashMap<>();

    @Override
    public Optional<NotificationOutboxEntry> findByIdempotencyKey(String organizationId, String idempotencyKey) {
        String id = idempotencyIndex.get(organizationId + "|" + idempotencyKey);
        return id == null ? Optional.empty() : Optional.ofNullable(byId.get(id));
    }

    @Override
    public void saveNew(NotificationOutboxEntry entry) {
        String idem = entry.organizationId() + "|" + entry.idempotencyKey();
        if (idempotencyIndex.putIfAbsent(idem, entry.id()) != null) {
            throw new IllegalStateException("duplicate idempotency key");
        }
        byId.put(entry.id(), entry);
    }

    @Override
    public void update(NotificationOutboxEntry entry) {
        byId.put(entry.id(), entry);
    }

    @Override
    public List<NotificationOutboxEntry> listPage(String organizationId, CollectionPosition after, int limit) {
        return byId.values().stream()
                .filter(entry -> entry.organizationId().equals(organizationId))
                .filter(entry -> after == null || after.isFollowedByDescendingTime(entry.createdAt(), entry.id()))
                .sorted(Comparator.comparing(NotificationOutboxEntry::createdAt).reversed().thenComparing(NotificationOutboxEntry::id))
                .limit(limit)
                .toList();
    }
}
