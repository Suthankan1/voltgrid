# VG-203 ACM / MSK cutover posture inventory

Dated 2026-12-02 (Asia/Colombo). Refs [#5](https://github.com/Suthankan1/voltgrid/issues/5) and [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen #5).

Closes the **Mac-documentable** portion of residual inventory “Live WSS/proxy cloud acceptance; ACM/MSK cutover”. Local Kafka/PostgreSQL/gRPC TLS lifecycle cells remain as in `04-…`–`07-…`. Does **not** apply AWS, issue ACM certificates, or provision MSK.

## Tip SHA

| Field | Value |
| --- | --- |
| Tip SHA (authoring) | `37399bd4` (post `#313` inventory refresh on `main`) |

## What exists in-repo today

| Surface | Evidence | Cutover status |
| --- | --- | --- |
| ALB ACM certificate ARN input | `infrastructure/terraform/environments/dev/variables.tf` (`acm_certificate_arn`) + `load-balancer.tf` HTTPS listener | Variable/wiring only — **no apply / no issued cert claimed** |
| AWS MSK cluster / SG | **No** `aws_msk_*` (or sibling) resources under `infrastructure/terraform` | **OPEN** — not implemented |
| Local Kafka TLS wire + expiry | `vg-203/04-…`, `06-…` + station Kafka TLS ITs | Mac-proven software cells |
| Local PG / gRPC cert lifecycle | `vg-203/05-…`, `07-…` | Mac-proven software cells |
| OCPP WSS / proxy cloud acceptance | `03-ocpp-proxy-trust.md` | Still external / cloud |

## Human cutover checklist (still OPEN)

1. Issue/validate ACM cert in target account/region; pass ARN into `acm_certificate_arn` without plaintext HTTP listeners.
2. Decide MSK vs self-managed Kafka; if MSK, add dedicated SG egress (cross-link VG-206 MSK SG residual) before production freeze.
3. Rotate trust stores with dual-trust window using local lifecycle patterns from `05-…`/`06-…`/`07-…`.
4. Prove live WSS termination + proxy trust on cloud edge (not claimed here).

## Automated Mac evidence

```bash
python3 tests/infrastructure/verify-vg203-acm-msk-cutover-posture.py
```

## Disposition

| Item | Disposition | Owner |
| --- | --- | --- |
| In-repo ACM ARN wiring inventory + no false MSK claim (this dossier) | `FIXED` (docs + static gate) | Infra / platform |
| ACM certificate issuance / ALB apply | `OPEN` | Infra |
| MSK provision + SG egress | `OPEN` | Infra |
| Live WSS/proxy cloud acceptance | `OPEN` | Platform + SRE |
| Zero-downtime / CRL-OCSP drills | `OPEN` | Security |

## Explicit non-claims

- Closure of [#5](https://github.com/Suthankan1/voltgrid/issues/5) or [#64](https://github.com/Suthankan1/voltgrid/issues/64)
- AWS apply, paid CA, MSK create, or production cutover success
- Edits to `#308` / `#310` / `#312` / `#315` lanes
