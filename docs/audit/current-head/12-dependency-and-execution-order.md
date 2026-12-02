# 12 — Dependency graph and execution order

**Audited SHA:** `e1fbe99c9da9a0f6aa38d3e9e7ecfffcd883271e`

## Stage 0 — Complete (this PR)

Audit package submitted. **STOP for owner approval.**

## Stage 1 — Delivery governance (first implementation wave after approval)

```mermaid
flowchart TD
  A[AUD-NEW-007 owner rulesets] --> B[AUD-NEW-005 main concurrency]
  B --> C[AUD-NEW-006 Operator Web viewport]
  B --> D[AUD-NEW-004 Driver Web CI]
  C --> E[CI release-candidate workflow]
  D --> E
  F[AUD-NEW-010 stale checkpoint docs] --> E
```

Parallel only where files do not conflict; still **one active implementation PR** by default.

## Stage 2 — Critical security/data

1. AUD-NEW-002 / F-SEC-002 driver auth fallback  
2. AUD-NEW-001 / F-SEC-001 Operations permission matrix  
3. AUD-NEW-003 / F-DATA-001 durable ticket references  
4. ENG-202-* VERIFY residuals including BFF multi-process (AUD-NEW-012)  
5. AUD-NEW-009 notification adapter gating  

## Stage 3+ — Follow programme 11 stages

VG-201 VERIFY → VG-202/SEC/CORE → VG-203 → charging truth OPS-01/VG-208 → driver/billing pilot → commercial expansion → differentiation.  
External gates remain open without blocking pure software VERIFY/IMPLEMENT behind fail-closed flags.

## Acyclic rule

No task may depend on a later-phase commercial activation to complete a security VERIFY. Activation tasks depend on gates in [15-human-external-gate-register.md](15-human-external-gate-register.md).
