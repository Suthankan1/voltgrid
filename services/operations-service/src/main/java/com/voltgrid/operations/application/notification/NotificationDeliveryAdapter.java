package com.voltgrid.operations.application.notification;

import com.voltgrid.operations.domain.notification.NotificationOutboxEntry;

public interface NotificationDeliveryAdapter {
    void deliver(NotificationOutboxEntry entry);
}
