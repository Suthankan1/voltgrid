CREATE INDEX idx_operational_tickets_org_updated_id
    ON operational_tickets (organization_id, updated_at DESC, id ASC);
