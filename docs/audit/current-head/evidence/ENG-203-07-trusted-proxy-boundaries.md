# ENG-203-07 — Review trusted proxy boundaries

| Field | Value |
| --- | --- |
| Task | `ENG-203-07` / #599 |
| Parent | #5 (VG-203) |
| Tested SHA | `1d170de64c761233a9b9d490fb7aaff7c4db0b49` (signed) |
| Candidate base | `75556d0605e8d9b6c85ac3b4af97685fb889784d` (`origin/main` after #1208) |
| Credit | ADR 0011; VG-203 `02`/`03`; existing `OcppHandshakeTransportSecurityTests`; Operator `sanitizeInternalReturnPath` + registration host gates |

## Acceptance mapping

| Criterion | Disposition |
| --- | --- |
| Forwarded headers | Trusted peer may present a single `X-Forwarded-Proto: https\|wss`; empty CIDRs ignore client-forged proto (fail-closed) |
| Host/proto spoofing | Untrusted peer + spoofed `Host` / `X-Forwarded-Host` / `X-Forwarded-Proto` → `403`; repeated proto headers rejected even from trusted CIDR; Operator registration rejects non-loopback Host/`X-Forwarded-Host` |
| WebSocket upgrade | `Upgrade`/`Connection` alone do not satisfy secure transport; plaintext `ws`/`http` rejected when required; interceptor is the OCPP upgrade gate |
| Redirect handling | Operator `sanitizeInternalReturnPath` blocks open redirects; OIDC callback strips unsafe `returnTo`; ALB inventory shows no HTTP:80→HTTPS redirect listener (edge HTTPS-only) |
| Record SHA/commands/counts/limitations | This document |

## Commands

```sh
cd services/station-service
./mvnw -Dtest=OcppHandshakeTransportSecurityTests test
# → 16/0/0

cd apps/operator-web
pnpm exec node --test tests/routes.test.mjs tests/station-registration-actions.test.mjs
# → 8/0/0
```

Artifacts: `/opt/cursor/artifacts/eng-203-07-ocpp-proxy.log`, `eng-203-07-operator-proxy.log`

## Changes in this delivery

- `OcppHandshakeTransportSecurityTests` — empty-CIDR spoof ignore, repeated forwarded-proto rejection, null remote address, invalid CIDR construction, host-header spoof without trusted peer
- Evidence document

## Limitations

- Live ALB TLS termination + populated production trusted-proxy CIDRs remain OPEN (owner/infra; ENG-203 inventory).
- `server.forward-headers-strategy` stays `none` under secure OCPP; framework rewriting is fail-closed at interceptor construction.
- Tracker ledger deferred (exclusive writer).
- Independent human review still required.
