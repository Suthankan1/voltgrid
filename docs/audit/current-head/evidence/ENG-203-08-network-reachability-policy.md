# ENG-203-08 — Verify network reachability policy

| Field | Value |
| --- | --- |
| Task | `ENG-203-08` / #600 |
| Parent | #5 (VG-203) |
| Tested SHA | `9f61b3bbf4917656839e05405fe0aaf88dc2598a` (signed) |
| Candidate base | `80a7f0caa8cb832d29142165cb18446d18bcfbb6` (`origin/main` after #1209) |
| Credit | ADR 0011; ENG-203-01 inventory; `verify-local-observability-ports.py`; Terraform `security.tf` / `database-network.tf` / ALB HTTPS-only |

## Acceptance mapping

| Criterion | Disposition |
| --- | --- |
| Enumerate exposed ports | Static inventory from **all** `*.tf` ingress rules + ALB listeners + Compose YAML host publishes |
| Prove internal-only unreachable from unauthorized networks | Exhaustive 7-rule allowlist (dest SG + source + ports + protocol); unexpected/retargeted rules fail; Authz/Ops `assign_public_ip=false`; RDS `publicly_accessible=false`; Compose publishes all `127.0.0.1` |
| Record SHA/commands/counts/limitations | This document |

## Commands

```sh
python3 tests/infrastructure/verify-vg203-network-reachability-policy.py
# → exit 0 (inventory printed)

python3 tests/infrastructure/verify-local-observability-ports.py
# → All five local observability endpoints publish on IPv4 loopback.
```

Artifacts: `/opt/cursor/artifacts/eng-203-08-reachability.log`, `eng-203-08-observability-ports.log`

## Changes in this delivery

- `tests/infrastructure/verify-vg203-network-reachability-policy.py` — exhaustive SG ingress allowlist across every env `*.tf`, destination-SG assertions, reject `aws_security_group_rule`/inline SG ingress/`network_mode: host`, PyYAML Compose publish parse with fail-closed omitted-host / non-loopback rejection, inline negative self-checks
- Evidence document

## Limitations

- No live VPC/ENI probe or AWS apply; Station `assign_public_ip=true` noted (ingress still ALB-SG-only).
- Compose publishes parsed via PyYAML short/long forms (credits `verify-local-observability-ports.py` for resolved config).
- Deeper Compose credential-leak / profile isolation is ENG-203-11.
- Tracker ledger deferred (exclusive writer).
- Independent human review still required.
