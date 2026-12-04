# 04 — Branch / PR / commit reconciliation

**Audited SHA:** `e1fbe99c9da9a0f6aa38d3e9e7ecfffcd883271e`
**Observation:** 2026-12-02T13:26:07Z

> **Current remote-branch census (Batch 005 / X-GIT-001):** Historical inventory below (261 branches at `e1fbe99`) is retained. The live frozen snapshot at observed main `7f26cedb…` (2026-12-04T06:19:17Z) is [evidence/X-GIT-001-branch-reconciliation.md](evidence/X-GIT-001-branch-reconciliation.md) — **72** heads, zero remote deletions. Landed via owner merge of [#1172](https://github.com/Suthankan1/voltgrid/pull/1172) (ordinary merge `3b64a445…`); clean replacement [#1173](https://github.com/Suthankan1/voltgrid/pull/1173) is superseded/conflicting and should be closed without merge.

> **Current PR census (Batch 005 / X-GIT-002):** [evidence/X-GIT-002-pr-reconciliation.md](evidence/X-GIT-002-pr-reconciliation.md) — **511** PRs retrieved (506 historical + 5 Batch 005 post-cutoff).

## Inventory

- PRs retrieved: 413 (cap 500; repository appears fully covered at this count)
- Merged: 385
- Closed-unmerged: 28
- Open: 0
- Remote branches: see `_raw/remote-branches.txt` (261)

## Priority reconciliation (requested PRs)

```
pr	state	branch	ahead	behind	diff_files	head	title
474	CLOSED_UNMERGED	{branch}	1	48	17	17b892f96e394a5e9e4aff392fda5b6bf5e6033d	feat(ops-02): operator tickets triage UI (fail-closed partner gates)
470	CLOSED_UNMERGED	cursor/drv-04-simulator-command-ui-1521	1	46	9	79fc0ebeb90d59f53763f02808f19d1628016597	feat(drv-04): driver SIMULATOR command evaluate chrome (fail-closed)
436	CLOSED_UNMERGED	cursor/flt-03-reimbursement-ui-1521	1	55	14	657fb5be1d9126d23cfcee0cebe8a01e6d733f23	feat(flt-03): operator reimbursement UI (fail-closed)
426	CLOSED_UNMERGED	feat/drv-08-reservations-ui	0	58	0	739d22e2cd1400471c58c2638aa4133de9ae3bad	feat(drv-08): driver reservations list UI (fail-closed claims)
395	CLOSED_UNMERGED	cursor/vg-205-unbounded-sequence-gap-c50c	1	58	13	98e16e37acc7f862cc226877cc930a8ab92a0175	fix(vg-205): fail-closed UNBOUNDED_SEQUENCE_GAP completeness
402	CLOSED_UNMERGED	cursor/vg-204-dispatch-peer-session-retry-c50c	1	63	4	de528012b855c50c3652ca02e857660355b51c77	fix(vg-204): defer dispatch when peer holds OCPP session
420	CLOSED_UNMERGED	feat/drv-03-vehicle-profile-ui	1	63	12	7d16c5d19a139bc71031d9405a28c9946dcc382d	feat(drv-03): driver vehicle profile UI (fail-closed claims)
417	CLOSED_UNMERGED	feat/drv-01-driver-oidc-signin	0	63	0	64250c9e88af0aa967905a327fbc086cc027ba8c	feat(drv-01): driver OIDC sign-in chrome (fail-closed)
411	CLOSED_UNMERGED	cursor/vg-204-generation-frame-toctou-c50c	1	64	9	52e02cbaf7571e75a4e8c829092a41c76daefbd4	fix(vg-204): fail-closed generation→frame TOCTOU
405	CLOSED_UNMERGED	cursor/vg-205-connector-row-version-c50c	1	68	7	3e81bdc19605d1f2939ef3a2e8489a057df9d28d	fix(vg-205): optimistic lock station connector updates
400	CLOSED_UNMERGED	cursor/drv-04-simulator-dispatch-path-1521	1	70	11	ce1be00ca972a5bab747bf526ad864efe8f8d876	feat(drv-04): SIMULATOR product dispatch path (no LIVE hardware)
419	MERGED	feat/drv-03-vehicle-list-ui	1	61	10	07c8099d27f733da3caa70bcc1809a51815ba6a1	feat(drv-03): wire driverVehicles list into /vehicles chrome
421	MERGED	feat/drv-01-driver-oidc-signin	1	62	23	248fec375006aa9b013317209c7fa1b7d51f6a09	feat(drv-01): driver OIDC sign-in chrome (fail-closed)
422	MERGED	fix/vg-204-dual-context-peer-dispatch-it	1	26	5	88045ecd88b49b69a509d20e8f1998a8c5b27527	fix(vg-204): defer dispatch when peer holds OCPP session
459	MERGED	feat/pay-01-tariff-ui	1	4	12	8bd1eae39336bd272f5f6e589d73952a89929596	feat(pay-01): operator tariff UI (fail-closed)
460	MERGED	feat/enr-03-solar-bess-ui	1	3	10	87e3f996fcad516826bb1d79c8cb6e64bb8b1bb9	feat(enr-03): operator solar/BESS UI (fail-closed)
462	MERGED	feat/mic-01-operator-micromobility-ui	1	2	15	3b3f3947024ba45a86634cf40619f224ede98efc	feat(mic-01): operator micromobility UI (fail-closed)

```

### Classification summary

| PR | Classification | Notes |
|---:|---|---|
| #474 | UNIQUE_PARTIAL / MALFORMED_BRANCH | Product tickets UI SAME on main; e2e/routes test DIFF remain; head=`{branch}` |
| #470 | SUPERSEDED | All listed product files SAME on main |
| #436 | SUPERSEDED_PARTIAL | Product UI SAME; routes/shell/test DIFF likely drift |
| #426 | SUPERSEDED | ahead=0 vs main |
| #395 | SUPERSEDED_PARTIAL | Completeness logic SAME; graphql schema DIFF residual |
| #402 | SUPERSEDED | Relay + tests SAME (#422 replacement landed) |
| #420 | SUPERSEDED_BY_#419 | Alternate `vehicle-*.ts` names; main has `driver-vehicle-api.ts` from #419 |
| #417 | SUPERSEDED | ahead=0; replaced by merged #421 |
| #411 | SUPERSEDED | TOCTOU fencing SAME on main |
| #405 | SUPERSEDED | Connector `@Version` on main via `V65__station_connector_row_version.sql` (not V60) |
| #400 | SUPERSEDED_PARTIAL | Policy SAME; some api/graphql DIFF vs later landings — verify no unique LIVE-safety loss |
| #419/#421/#422 | MERGED | Replacements confirmed |
| #459/#460/#462 | MERGED | Recent UI; merge-before-CI issue applies to #459/#460 |

## All closed-unmerged PRs

| PR | Branch | Title |
|---:|---|---|
| #474 | `{branch}` | feat(ops-02): operator tickets triage UI (fail-closed partner gates) |
| #470 | `cursor/drv-04-simulator-command-ui-1521` | feat(drv-04): driver SIMULATOR command evaluate chrome (fail-closed) |
| #436 | `cursor/flt-03-reimbursement-ui-1521` | feat(flt-03): operator reimbursement UI (fail-closed) |
| #426 | `feat/drv-08-reservations-ui` | feat(drv-08): driver reservations list UI (fail-closed claims) |
| #420 | `feat/drv-03-vehicle-profile-ui` | feat(drv-03): driver vehicle profile UI (fail-closed claims) |
| #417 | `feat/drv-01-driver-oidc-signin` | feat(drv-01): driver OIDC sign-in chrome (fail-closed) |
| #411 | `cursor/vg-204-generation-frame-toctou-c50c` | fix(vg-204): fail-closed generation→frame TOCTOU |
| #405 | `cursor/vg-205-connector-row-version-c50c` | fix(vg-205): optimistic lock station connector updates |
| #402 | `cursor/vg-204-dispatch-peer-session-retry-c50c` | fix(vg-204): defer dispatch when peer holds OCPP session |
| #400 | `cursor/drv-04-simulator-dispatch-path-1521` | feat(drv-04): SIMULATOR product dispatch path (no LIVE hardware) |
| #395 | `cursor/vg-205-unbounded-sequence-gap-c50c` | fix(vg-205): fail-closed UNBOUNDED_SEQUENCE_GAP completeness |
| #368 | `test/ops-06-predictive-maintenance-tip` | test(ops-06): predictive maintenance tip regression + shutdown-DISABLE |
| #366 | `test/ops-04-sla-analytics-tip` | test(ops-04): SLA analytics tip regression (public uptime DISABLED) |
| #359 | `test/enr-01-load-management-tip` | test(enr-01): load management tip regression (dynamic DISABLED) |
| #342 | `test/auth-01-rfid-token-tip` | test(auth-01): RFID/token management tip regression |
| #340 | `test/core-03-evse-capability-tip` | test(core-03): EVSE capability model tip regression |
| #337 | `test/vg-202-ownership-mapping-tip` | test(vg-202): historical ownership mapping tip regression |
| #334 | `docs/vg-206-iac-disposition-tip` | docs(vg-206): IaC finding disposition tip regression |
| #322 | `test/vg-202-durable-bff-session-tip` | test(vg-202): durable BFF session tip regression (logout/expiry/capaci |
| #319 | `test/vg-208-malformed-invalid-call-frames` | test(vg-208): extend live WS malformed/invalid CALL frame matrix |
| #308 | `feat/ops-01-remote-command-capability-ui` | feat(ops-01): wire remote-command capability status into operator UI |
| #249 | `cursor/drv-05-live-session-graphql-ab2e` | feat(drv-05): GraphQL driverLiveSession with fail-closed payment (#64) |
| #248 | `cursor/drv-02-discovery-graphql-surface-ab2e` | feat(drv-02): GraphQL discoverSites with durable site catalog (#64) |
| #207 | `cursor/vg-208-auth01-reland-475f` | fix(vg-208): AUTH-01 token fingerprint backfill and live revoke |
| #206 | `cursor/vg-208-remote-start-id-reland-475f` | fix(vg-208): database-enforced remoteStartId allocator |
| #114 | `remediation/vg-202-transaction-jwt-matrix` | test(station): transaction GraphQL signed JWT authorization matrix |
| #106 | `remediation/vg-208-durable-dispatch-clean` | VG-208: Recover committed OCPP commands without storing raw RFID token |
| #105 | `remediation/vg-208-durable-dispatch` | VG-208: Recover committed OCPP commands without storing raw RFID token |

## Branch retention policy

Do **not** delete remote branches until owner approves classifications above. Malformed `{branch}` must be retained until #474 e2e unique hunks are dispositioned.

## Unknowns

- Full peak concurrency (~47 open PRs historically) cannot be reconstructed from current zero-open snapshot alone.
- Commits made unreachable by force-push lack before/after SHAs in timeline API payloads.
