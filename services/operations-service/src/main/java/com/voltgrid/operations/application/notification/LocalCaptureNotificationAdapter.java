package com.voltgrid.operations.application.notification;

import com.voltgrid.operations.domain.notification.NotificationOutboxEntry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Sandbox capture adapter — never calls paid providers.
 */
@Component
@Profile("notification-sandbox & !prod & !production")
public class LocalCaptureNotificationAdapter implements NotificationDeliveryAdapter {

    private static final Logger log = LoggerFactory.getLogger(LocalCaptureNotificationAdapter.class);
    private final List<NotificationOutboxEntry> captured = new ArrayList<>();

    @Override
    public synchronized void deliver(NotificationOutboxEntry entry) {
        captured.add(entry);
        log.debug("OPS-03 local capture: id={} event={} channel={}",
                entry.id(), entry.eventType(), entry.channel());
    }

    public synchronized List<NotificationOutboxEntry> captured() {
        return List.copyOf(captured);
    }

    /** Test helper — clears sandbox captures between cases. */
    public synchronized void clearCaptured() {
        captured.clear();
    }
}
