ALTER TABLE notification_outbox
    DROP CONSTRAINT chk_notification_outbox_status,
    ADD CONSTRAINT chk_notification_outbox_status
        CHECK (status IN ('QUEUED', 'SENT_LOCAL', 'FAILED', 'SKIPPED_OPT_OUT', 'SKIPPED_DISABLED', 'QUARANTINED'));
