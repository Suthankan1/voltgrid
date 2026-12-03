-- Only driver-originated start commands capture a signed subject.
ALTER TABLE station_commands
    ADD COLUMN driver_subject_id VARCHAR(255),
    ADD COLUMN driver_started_at TIMESTAMPTZ;
