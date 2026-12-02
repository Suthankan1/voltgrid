# VG-202 — Durable shared operator BFF session store

- **Refs**: [#4](https://github.com/Suthankan1/voltgrid/issues/4), [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen #4)
- **Closes residual from**: ADR [0002](../../../../adr/0002-operator-browser-session-architecture.md); VG-204 fault matrix “Shared multi-replica BFF sessions” DESIGN-BLOCKED cell

## Change

| Item | Delivery |
|---|---|
| Store API | `createMemoryAuthStore` / `createDirectoryAuthStore` / `createAuthStore` with `save` |
| Shared durability | `VOLTGRID_AUTH_STORE_DIR` → per-handle JSON under `logins/` and `sessions/` |
| Multi-process | Dual-process Node test reads/updates/deletes across processes |
| Auth paths | Refresh/org-switch/mutation checks use value snapshots; refresh locks stay process-local |
| Cookie contract | Opaque HttpOnly handle unchanged; tokens never browser-visible |

## Evidence

```bash
cd apps/operator-web
pnpm test
# tests 291, pass 291, fail 0
```

Includes `tests/auth-store-shared.test.mjs` (directory save + two-process share) and existing opaque-handle cases.

## Not claimed

- Managed Redis/Postgres session service or encrypted-at-rest KMS wrapping
- Cross-region active-active session routing
- Closure of #4 / #12 / #64
- Commercial activation enablement

Tip regression: [17-durable-bff-session-store-tip-regression.md](17-durable-bff-session-store-tip-regression.md).
