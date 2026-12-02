-- Rows created before this migration remain immediately eligible for recovery.
ALTER TABLE station_command_dispatches ADD COLUMN next_scheduled_attempt_at TIMESTAMPTZ;
