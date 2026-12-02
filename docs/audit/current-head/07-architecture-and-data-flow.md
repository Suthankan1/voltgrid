# 07 — Architecture and data-flow (current head)

**Audited SHA:** `e1fbe99c9da9a0f6aa38d3e9e7ecfffcd883271e`

## Runtime components (reconstructed from source layout + wiring)

```mermaid
flowchart LR
  subgraph clients
    OW[Operator Web BFF/Next]
    DW[Driver Web Next]
  end
  subgraph services
    AS[authorization-service]
    SS[station-service]
    OS[operations-service]
  end
  IdP[(OIDC IdP)]
  PG[(PostgreSQL)]
  KF[(Kafka)]
  OCPP[OCPP 2.0.1 WS stations]

  OW -->|OIDC| IdP
  DW -->|OIDC| IdP
  OW -->|Bearer + X-Tenant-Id GraphQL/HTTP| SS
  OW --> OS
  DW -->|Bearer / env fallback GraphQL| SS
  SS -->|org access check| AS
  OS -->|organization-access| SS
  SS --> PG
  OS --> PG
  AS --> PG
  SS --> KF
  KF --> OS
  OCPP --> SS
```

## Trust boundaries

1. **Operator BFF session** — cookie → directory/memory store → access token → Station/Operations APIs.
2. **Driver session** — cookie/OIDC; **residual env Bearer fallback** (F-SEC-002).
3. **Operations filter** — Bearer JWT + Station `organization-access`; roles parsed but not consistently enforced per operation (F-SEC-001).
4. **Station device identity** — OCPP handshake credentials separate from human JWT.
5. **Outbox/Kafka** — Station domain write → outbox → relay → Operations projections.

## Domain boundaries

| Module | Owns |
|---|---|
| authorization-service | Tokens/RFID authorization decisions |
| station-service | Stations, OCPP, transactions, driver/operator GraphQL, many commercial foundations |
| operations-service | Tickets, notifications, complaints, SLA, fraud, maintenance projections |
| operator-web | Operator UX + BFF OIDC |
| driver-web | Driver PWA shell + journeys |

## End-to-end pilot journey (desired vs actual)

Desired: auth → discover → tariff → start → observe → stop → pay → receipt → history.  
Actual: foundations exist with many DISABLED gates; LIVE hardware/payment/provider paths fail-closed or NoOp; acceptance not owner-signed.
