# Security policy

## Project and supported scope

VoltGrid is an EV charging network platform (CSMS) with Station, Authorization and Operations services, Driver and Operator web applications, PostgreSQL, Kafka and OCPP 2.0.1. It is under active development. The repository's previous AWS development environment was retired; local or hosted CI verification is not production or commercial certification.

| Version or deployment | Support status |
| --- | --- |
| Current `main` | Primary target for vulnerability reports and fixes |
| Historical commits, branches and development images | No guaranteed backports; reproduce on current `main` where safe |
| Production or commercial deployments | No security support commitment is established by this policy |

Report a vulnerability in an older revision if it may still affect current code, a published artifact or previously exposed credentials. Do not assume a merged fix has been deployed.

## Reporting a vulnerability privately

Use [GitHub Security Advisories](https://github.com/Suthankan1/voltgrid/security/advisories) and select **Report a vulnerability** if private vulnerability reporting is available. A direct link is [private vulnerability report](https://github.com/Suthankan1/voltgrid/security/advisories/new).

If private reporting is not enabled or the form is unavailable, ask the [repository owner](https://github.com/Suthankan1) for a private reporting channel without sharing vulnerability details publicly. A public issue may be used only to request a private channel, not to describe the vulnerability.

Do not post exploit details, credentials, personal information, affected customer records or unredacted logs in public issues, PRs, discussions or CI artifacts. Use the private channel for follow-up. Do not assume a public repository or issue is an authorization to test a live deployment.

Include, where available:

- A short description, affected component and affected commit or version.
- Preconditions, expected and observed behavior, and realistic impact.
- Minimal reproducible steps using synthetic data in an isolated local environment.
- Sanitized logs or screenshots and a suggested mitigation, if known.
- Whether credentials or personal data may have been exposed, without copying their values.
- A way to contact you privately for clarification and coordinated disclosure.

The maintainer will assess reports as resources permit, validate the finding, prioritize containment and remediation, and coordinate disclosure when appropriate. No guaranteed response time, patch deadline, bounty or legal safe-harbor agreement is promised by this document.

## Security research boundaries

Use a local checkout, isolated containers and synthetic identities, tokens, stations, payments and meter data. Obtain separate written permission before testing any third-party or live system.

Do not:

- Access or retain other people's data, test credentials outside your control or attempt lateral movement.
- Send real charging, power-management or electrical commands to physical equipment.
- Initiate real payment captures, refunds, roaming settlement or utility dispatch.
- Perform denial-of-service, destructive testing, production load tests or social engineering.
- Circumvent provider agreements, hardware safety controls or platform authorization.

Stop if testing unexpectedly reaches a live system or exposes sensitive data. Preserve only minimal sanitized evidence and notify the maintainer privately.

## Security-sensitive surfaces

Reports are especially valuable for:

- OCPP/WebSocket device enrollment, credential binding, session ownership, command authorization and replay.
- OIDC login/callback flows, token validation, refresh rotation, logout, shared BFF session storage and cross-replica revocation.
- HTTP, GraphQL and gRPC authentication, operation-specific authorization, tenant isolation, resource ownership and input bounds.
- PostgreSQL migration and runtime roles, encrypted session envelopes, retention, backup and restore.
- Kafka/outbox ordering, idempotency, replay, quarantine and event integrity.
- Payment, wallet, settlement and charging-command state transitions; fail-closed commercial activation.
- Dependency and container integrity, GitHub Actions permissions, fork isolation, artifact handling, infrastructure and secret management.
- Exposure of credentials, opaque session handles, personal information or tenant data through logs, telemetry, browser traces or artifacts.

## Remediation and release

Security fixes require a scoped PR and regression tests, including negative and cross-tenant cases where applicable. Use the [repository PR template](.github/pull_request_template.md) and [required-check plan](docs/development/completion/REQUIRED-CHECKS.md). Avoid public issue descriptions or PR details that disclose an unremediated vulnerability; coordinate a restricted fix and advisory with the maintainer when necessary.

Revoke or rotate exposed credentials through their authoritative provider; removing a value from Git history alone does not revoke it. Do not rewrite shared history or delete evidence without owner approval. Keep sensitive incident details outside public tracking.

Record affected and tested revisions, remediation, relevant CI, actual merge evidence, rollout status and remaining limitations. Green CI does not prove production security, hosted fork isolation, an independent penetration test or regulatory compliance.

The [live blocker register](docs/development/completion/BLOCKERS.md), [external gate register](docs/programme/recovery-2026-12-02/13-human-and-external-gates.md) and [session topology ADR](docs/adr/0018-multi-replica-browser-sessions.md) distinguish technical evidence from production and owner acceptance. Keep unresolved activation gates fail-closed.

## Contributor obligations

Read [AGENTS.md](AGENTS.md) before automated or assisted changes. Use synthetic fixtures, least-privilege credentials and reviewed immutable Action references. Never commit actual secrets, private environment files, production database contents, Terraform state or unredacted authentication artifacts. Report suspected exposure privately rather than reproducing it in a public PR.
