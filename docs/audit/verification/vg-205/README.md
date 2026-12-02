# VG-205 Verification

This directory contains verification evidence for Milestone **VG-205: Bounded data access, integrity and database lifecycle** ([Issue #7](https://github.com/Suthankan1/voltgrid/issues/7)).

## Reports

- [02-bounded-data-access-and-database-lifecycle.md](02-bounded-data-access-and-database-lifecycle.md)
- [03-transaction-receipt-boundaries.md](03-transaction-receipt-boundaries.md)
- [04-station-and-authorization-restore.md](04-station-and-authorization-restore.md)
- [05-station-database-side-list-bounds.md](05-station-database-side-list-bounds.md)
- [06-transaction-database-side-list-bounds.md](06-transaction-database-side-list-bounds.md)
- [07-membership-site-organization-list-bounds.md](07-membership-site-organization-list-bounds.md)
- [08-station-graphql-workload.md](08-station-graphql-workload.md)
- [09-page-limits-indexes-optimistic-lock.md](09-page-limits-indexes-optimistic-lock.md)
- [10-restore-replay-boot-and-retention-safety.md](10-restore-replay-boot-and-retention-safety.md)
- [11-owner-counsel-retention-purge-policy-posture.md](11-owner-counsel-retention-purge-policy-posture.md)
- [12-release-freeze-restore-replay-drill.md](12-release-freeze-restore-replay-drill.md)
- [13-page-limits-indexes-optimistic-lock-tip-regression.md](13-page-limits-indexes-optimistic-lock-tip-regression.md)
- [14-station-list-explain-plans.md](14-station-list-explain-plans.md)
- [15-restore-replay-boot-tip-regression.md](15-restore-replay-boot-tip-regression.md)
- [16-unbounded-sequence-gap.md](16-unbounded-sequence-gap.md) — `UNBOUNDED_SEQUENCE_GAP` fail-closed completeness status (BUG-001 follow-up)
- [18-authorization-token-optimistic-lock.md](18-authorization-token-optimistic-lock.md) — AUTH-01 token `@Version` / `row_version` (dossier `16`/`17` reserved for open tip cells `#395`/`#397` siblings)
- [19-station-connector-optimistic-lock.md](19-station-connector-optimistic-lock.md) — connector `@Version` + equal-timestamp status fail-closed (`V65`)
- [20-station-credential-optimistic-lock.md](20-station-credential-optimistic-lock.md) — Station credential rotate/revoke `@Version` / `row_version` (`V61`).
- [21-charging-transaction-optimistic-lock.md](21-charging-transaction-optimistic-lock.md) — charging_transactions `@Version` / managed-load writer (dossier `19`/`20` reserved for open connector/credential cells)
- [22-site-optimistic-lock.md](22-site-optimistic-lock.md) — sites `@Version` / `row_version` for geospatial RMW
- [23-reservation-optimistic-lock.md](23-reservation-optimistic-lock.md) — reservations `@Version` / `row_version` for cancel/expire RMW
