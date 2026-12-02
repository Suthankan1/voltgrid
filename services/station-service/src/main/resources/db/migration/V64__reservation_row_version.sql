-- VG-205 selective optimistic lock for reservations.
-- JpaReservationStore mutates ReservationEntity in place on cancel/expire paths (RMW),
-- so JPA @Version is safe. Stations remain excluded (detached rebuild writers).
-- V60/V61/V63 reserved for open connector/credential/site cells; V62 is tip transaction.
ALTER TABLE reservations
    ADD COLUMN IF NOT EXISTS row_version BIGINT NOT NULL DEFAULT 0;
