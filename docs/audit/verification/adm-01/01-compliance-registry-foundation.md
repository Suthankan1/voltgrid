# ADM-01 compliance registry foundation

Dated 2026-12-01 (Asia/Colombo). Technical foundation for [#17](https://github.com/Suthankan1/voltgrid/issues/17).

## Scope

1. Flyway `V27__create_compliance_authority_registry.sql` — versioned `compliance_authority_records` with CPO/EMSP/exemption types, review statuses, effective/expiry, supersession, org/site/station scope, and runtime-role DML grants.
2. Legal source register `docs/compliance/legal-source-register.md` — all entries `UNVERIFIED_BY_COUNSEL`.
3. Default `UnverifiedLegalSourceRegistry` always returns false until owner/counsel updates verification.
4. `CommercialActivationGate` denies missing org/records, unverified legal sources, non-ACTIVE latest versions, not-yet-effective and expired authorities; requires both `CPO_AUTHORITY` and `EMSP_REGISTRATION`.

## Evidence

```bash
cd services/station-service
./mvnw -Dtest=CommercialActivationGateTests,ComplianceAuthorityRegistryMigrationTests test
# Tests run: 6, Failures: 0, Errors: 0, Skipped: 0
# BUILD SUCCESS
```

Migration IT applied Flyway through v27 and rejected invalid `review_status` (`APPROVED`). Gate unit tests cover no-records, unverified source, expired, rejected-latest-version, and allow-only-when counsel-verified ACTIVE pair is present.

## Not claimed

- Counsel verification of any Sri Lankan regulatory instrument
- Reviewer UI, expiry alerts/notifications, or operator-visible status surfaces
- Wiring the gate into live commercial activation HTTP/GraphQL paths
- Closure of #17
