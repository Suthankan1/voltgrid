# Architecture Decision Records

This directory contains Architecture Decision Records (ADRs) for VoltGrid.

An ADR documents an important architectural decision, including:

- the problem or context
- the decision made
- alternatives considered
- consequences of the decision

Current reconciliation of ADR decision state against source and evidence (Batch 005 / X-DOC-002) lives in [X-DOC-002-adr-reconciliation.md](../audit/current-head/evidence/X-DOC-002-adr-reconciliation.md). Design approval is not production rollout. No ADR in this set is superseded; ADR 0018 extends ADR 0002.

## Index of Architecture Decision Records

| ADR | Title | Documented status | Current disposition (audited main) |
| --- | --- | --- | --- |
| [0001](0001-human-identity-and-external-oidc-provider.md) | Human Identity and External OIDC Provider | Selected Approach | accepted + implemented + verified (fixtures) |
| [0002](0002-operator-browser-session-architecture.md) | Operator Browser Session Architecture | Selected Approach | accepted + implemented; multi-replica store in 0018 |
| [0003](0003-organization-and-resource-ownership.md) | Organization and Resource Ownership | Selected Approach | accepted + implemented (software) |
| [0004](0004-role-and-permission-model.md) | Role and Permission Model | Selected Approach | accepted + implemented (software) |
| [0005](0005-charging-station-device-authentication.md) | Charging Station Device Authentication | Selected Approach | accepted + implemented (software) |
| [0006](0006-internal-service-identities.md) | Internal Service Identities | Selected Approach | accepted + implemented |
| [0007](0007-charging-token-fingerprint-key-management.md) | Charging Token Fingerprint Key Management | Selected Approach | accepted + implemented |
| [0008](0008-administrative-audit-trail.md) | Administrative Audit Trail | Selected Approach | accepted + implemented (partial surface) |
| [0009](0009-secure-configuration-profiles.md) | Secure Configuration Profiles | Selected Approach | accepted + implemented |
| [0010](0010-migration-and-compatibility-strategy.md) | Migration and Compatibility Strategy | Selected Approach | accepted + implemented |
| [0011](0011-transport-encryption-and-network-boundaries.md) | Transport Encryption and Network Boundaries | Decision body | accepted + implemented; B-OPENSSL-TLS limits local TLS fixture |
| [0012](0012-distributed-reliability-ordering-and-fencing.md) | Distributed Reliability and Fencing | Accepted | accepted + implemented + verified |
| [0013](0013-bounded-data-access-and-database-lifecycle.md) | Bounded Data Access and Database Lifecycle | Accepted | accepted + implemented |
| [0014](0014-devsecops-and-supply-chain-security.md) | DevSecOps and Supply-Chain Security | Approved | accepted + implemented + verified (static); B-FORK/#555 open |
| [0015](0015-observability-sre-and-recovery-readiness.md) | Observability and SRE Baseline | Approved | accepted + instrumentation implemented; collectors optional locally |
| [0016](0016-ocpp-meter-values-and-command-lifecycle.md) | OCPP MeterValues and Command Lifecycle | Approved (amended) | accepted + implemented + verified (software) |
| [0017](0017-same-aggregate-outbox-claim-ordering.md) | Same-Aggregate Outbox Claim Ordering | Accepted | accepted + implemented + verified |
| [0018](0018-multi-replica-browser-sessions.md) | Multi-replica browser sessions | Selected (AUD-NEW-012) | software verified in isolation; production blocked under B-SESSION |
