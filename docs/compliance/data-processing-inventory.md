# Data processing inventory (ADM-02)

Dated 2026-12-01 (Asia/Colombo). Technical inventory of fields currently present in VoltGrid schemas. **Lawful basis, retention periods, and processor appointments are counsel-unverified.** Do not treat this as a PDPA Record of Processing Activities approval.

Sources: Flyway migrations on `main` at inventory time. Synthetic seed emails are fixtures, not production subjects.

| system | table.column | category | purpose (engineering) | controller/processor (candidate) | retention class (candidate) | location | recipients (candidate) | notes |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| station-service | `organization_memberships.user_id` | personal identifier | tenant membership binding to OIDC subject | VoltGrid (candidate controller) | account lifecycle | Postgres (local/dev) | IdP (issuer of subject) | External IdP subject; not deletable without membership workflow |
| station-service | `organization_memberships.user_email` | contact PII | operator display / membership audit aid | VoltGrid (candidate controller) | erasable profile candidate | Postgres | none yet | Synthetic seeds `admin@voltgrid.lk`, `operator@voltgrid.lk` |
| station-service | `administrative_audit_events.actor_id` | personal identifier | accountability for admin actions | VoltGrid | financial/legal retention candidate | Postgres | security/compliance reviewers | Append-oriented; purge blocked without counsel policy |
| station-service | `administrative_audit_events.metadata` | free-text (may contain PII) | contextual audit detail | VoltGrid | financial/legal retention candidate | Postgres | security/compliance reviewers | Must stay free of raw tokens/secrets |
| station-service | `station_credentials.password_hash` | credential secret | station BASIC_AUTH verification | VoltGrid | credential lifecycle | Postgres | none | Hash only; never log plaintext |
| station-service | `station_commands.token_fingerprint` | token derivative | correlate sealed command auth without raw RFID | VoltGrid | session/command lifecycle | Postgres | authorization-service (fingerprint issuer) | Raw RFID must not be stored |
| station-service | `station_command_dispatches.payload` (ciphertext) | sealed operational payload | durable command dispatch | VoltGrid | command lifecycle | Postgres | station runtime | Ciphertext; not raw RFID |
| station-service | `outbox_events.payload` | operational event JSON | reliable domain event publish | VoltGrid | operational retention (existing purge window) | Postgres → Kafka | operations consumers | Dry-run count before purge; no PII claim verified |
| station-service | `charging_transactions.*` | operational metering | charge session truth | VoltGrid / CPO (candidate) | financial/legal retention candidate | Postgres | billing (future) | No driver identity column today |
| station-service | `station_meter_values.*` | operational metering | energy samples | VoltGrid / CPO | operational/financial candidate | Postgres | billing (future) | No direct personal identifiers |
| authorization-service | `authorization_tokens.token_fingerprint` | token derivative | local authorize list | VoltGrid | token lifecycle | Postgres | station-service | Fingerprint only |
| authorization-service | `authorization_tokens.organization_id` | tenant identifier | token ownership / isolation | VoltGrid | token lifecycle | Postgres | station-service | Required; legacy rows quarantined as `org_unscoped_legacy` |
| authorization-service | `authorization_tokens.assigned_user_id` | personal identifier (optional) | user↔token binding | VoltGrid | token lifecycle | Postgres | operators (future) | Null when unassigned; counsel-unverified lawful basis |
| authorization-service | `authorization_tokens.token_suffix` | non-secret display fragment | operator masking aid | VoltGrid | token lifecycle | Postgres | operators (future) | Not the full RFID |
| authorization-service | `authorization_token_audit_events.*` | accountability | issue/assign/revoke audit | VoltGrid | financial/legal retention candidate | Postgres | security/compliance reviewers | Append-oriented; no raw RFID |
| operations-service | `processed_event_receipts.*` | operational idempotency | exactly-once consume | VoltGrid | operational retention (existing purge) | Postgres | none | No personal columns |
| operations-service | `station_status_projections.*` | operational status | operator console projection | VoltGrid | live operational | Postgres | operator-web | Tenant-scoped; no email columns |
| operator-web / BFF | session cookies / OIDC tokens | authentication secret | browser session | VoltGrid + IdP | session | browser / BFF memory | IdP | Not persisted in station DB |
| logs / metrics | MDC / labels | observability | incident triage | VoltGrid | short ops retention | local observability stack | operators | Policy: no PII, RFID, credentials in MDC/labels |

## Retention dry-run policy (engineering)

1. Existing operational purges (`outbox_events`, `processed_event_receipts`) must support **dry-run counts** that leave rows intact.
2. No destructive purge of memberships, audit events, credentials, or tokens without an owner-approved retention policy and counsel review.
3. Export/deletion request workflows are not implemented in this slice.

## External blockers

- Counsel confirmation of current Sri Lankan PDPA commencement and controller/processor roles (`src_pdpa_commencement` remains `UNVERIFIED_BY_COUNSEL` in the legal source register).
- Approved retention schedule distinguishing financial/legal hold vs erasable profile data.
- Processor register, breach/rights runbooks, and restore tests after any future purge activation.
