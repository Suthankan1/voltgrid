# AUD-NEW-003 — Durable operational ticket references

**Finding** F-DATA-001

**Base** `0b2f9cdf401b0783d7d8cfb26fe94756de9fc3c5`

Operations ticket and complaint intake now use one PostgreSQL sequence shared by all Operations instances. Flyway V13 locks the ticket table against writes while it seeds the sequence above the greatest existing numeric suffix in the legacy format. An empty database starts at one. Stored references, the `VG-T-<organization>-<number>` format, and tenant-scoped uniqueness are preserved. The Operations runtime role receives sequence usage when present. Sequence gaps are expected after failed writes.

For rollout, pause and drain ticket and complaint writes from all legacy Operations instances before applying V13. Resume writes through the updated instances after migration. The legacy local counter and the database sequence can issue overlapping references if their writers run together.

PostgreSQL integration tests cover the upgrade from V12 with existing references, fresh sequence initialization, runtime-role privileges, two concurrent intake service instances, and a replacement instance using the same database. Existing intake coverage checks that idempotent replay returns the original reference.

Local verification with `mvn -o -f services/operations-service/pom.xml test` passed all 163 tests.
