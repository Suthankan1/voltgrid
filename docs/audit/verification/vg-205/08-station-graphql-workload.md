# VG-205 — Station GraphQL alias and complexity workload

- **Refs**: [#7](https://github.com/Suthankan1/voltgrid/issues/7) only (do not reopen)
- **Base**: main `0d293ee` (after #126)
- **Aligned with**: Operations `GraphQlSecurityConfiguration` (alias ≤20, complexity ≤1500, depth ≤15)

## Change

Station Service `GraphQlSecurityConfiguration` adds:

- Alias budget enforcement before operation execution (max 20, including fragment expansions).
- `MaxQueryComplexityInstrumentation` with page-aware costs for list fields (`stations`, transactions, memberships, sites, organizations, audit events, meter samples). Unpaginated lists cost as size 500; explicit `size` clamps to 1–100.

## Tests

```bash
cd services/station-service
./mvnw -Dtest=StationGraphQlWorkloadIntegrationTests test
```

| Case | Status |
| --- | --- |
| 21 aliases via fragment rejected | expected |
| Eight `stations(size:100)` aliases exceed complexity | expected |
| One `stations(size:100)` plus ordinary alias allowed | expected |

## Not claimed

- Retention activation, restore+replay boot, Station EXPLAIN plans.
- Closure of #7.
