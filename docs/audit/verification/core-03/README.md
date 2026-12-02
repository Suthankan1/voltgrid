# CORE-03 Verification

Verification evidence for **CORE-03: EVSE capability model** ([Issue #20](https://github.com/Suthankan1/voltgrid/issues/20)).

## Reports

- [01-evse-capability-foundation.md](01-evse-capability-foundation.md) — Separate EVSE identity, optional connector capability columns (NULL = unknown), validator; no invented hardware ratings.
- [02-connector-capability-graphql-update.md](02-connector-capability-graphql-update.md) — `updateConnectorCapability` mutation with optimistic versioning; unknown stays unknown.
- [03-evse-capability-tip-regression.md](03-evse-capability-tip-regression.md) — Tip regression + static Mac contract (fail-closed commands; gates DISABLED).
- [04-connector-capability-operator-ui.md](04-connector-capability-operator-ui.md) — Operator station connectors capability chrome (Unknown stays unknown; hardware verification DISABLED).
