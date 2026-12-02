package com.voltgrid.operations.domain.notification;

/**
 * Outbox states. SENT_LOCAL means sandbox capture only — not provider delivery.
 */
public enum NotificationDeliveryStatus {
    QUEUED,
    SENT_LOCAL,
    FAILED,
    SKIPPED_OPT_OUT,
    SKIPPED_DISABLED,
    QUARANTINED
}
