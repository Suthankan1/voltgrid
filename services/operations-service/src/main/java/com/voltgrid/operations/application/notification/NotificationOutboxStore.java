package com.voltgrid.operations.application.notification;

import com.voltgrid.operations.domain.notification.NotificationOutboxEntry;

import java.util.List;
import java.util.Optional;

public interface NotificationOutboxStore {
    Optional<NotificationOutboxEntry> findByIdempotencyKey(String organizationId, String idempotencyKey);

    void saveNew(NotificationOutboxEntry entry);

    void update(NotificationOutboxEntry entry);

    List<NotificationOutboxEntry> listByOrganization(String organizationId);
}
