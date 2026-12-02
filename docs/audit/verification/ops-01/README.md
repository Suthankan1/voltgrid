# OPS-01 Verification

Verification evidence for **OPS-01: Production remote operations** ([Issue #23](https://github.com/Suthankan1/voltgrid/issues/23)).

## Reports

- [01-capability-gated-remote-commands.md](01-capability-gated-remote-commands.md) — Product GraphQL start/stop behind `STATION_COMMAND` + explicit `supported_commands_json` allow-list; unknown capability denies.
- [02-operator-remote-command-ui.md](02-operator-remote-command-ui.md) — Operator station detail Remote operations UI with fail-closed capability/freshness gating.
- [03-remote-command-capability-graphql-surface.md](03-remote-command-capability-graphql-surface.md) — `remoteCommandCapabilityStatus` / `evaluateRemoteStartCapability` GraphQL product surface.
- [04-remote-command-capability-ui-wire.md](04-remote-command-capability-ui-wire.md) — Operator UI wire to capability status (extended commands DISABLED; fail-closed).
