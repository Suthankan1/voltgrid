package com.voltgrid.operations.application.notification;

import com.voltgrid.operations.application.CollectionPosition;
import com.voltgrid.operations.application.OperationsCollectionBounds;
import com.voltgrid.operations.domain.notification.NotificationOutboxEntry;

import java.util.List;
import java.util.Optional;

public interface NotificationOutboxStore {
    Optional<NotificationOutboxEntry> findByIdempotencyKey(String organizationId, String idempotencyKey);

    void saveNew(NotificationOutboxEntry entry);

    void update(NotificationOutboxEntry entry);

    default List<NotificationOutboxEntry> listByOrganization(String organizationId) {
        return listPage(organizationId, null, OperationsCollectionBounds.MAX_LIST_ROWS);
    }

    List<NotificationOutboxEntry> listPage(String organizationId, CollectionPosition after, int limit);
}
