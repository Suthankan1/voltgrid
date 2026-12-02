CREATE INDEX idx_notification_outbox_org_created_id
    ON notification_outbox (organization_id, created_at DESC, id ASC);
