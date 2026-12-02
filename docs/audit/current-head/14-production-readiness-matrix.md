# 14 — Production readiness matrix

**Audited SHA:** `e1fbe99c9da9a0f6aa38d3e9e7ecfffcd883271e`

| Dimension | Status | Evidence |
|---|---|---|
| Locally runnable | Partial | Compose + services present; not fully re-verified this audit |
| Reproducible dev IaC | Partial | Terraform under infrastructure/terraform/environments/dev |
| Production architecture defined | Partial | ADRs + README; gaps in session topology |
| Provisioned production env | **No** | AWS retired (F-REL-001) |
| Merge governance | **Fail** | unprotected main (F-GOV-001) |
| Full RC CI | **Fail** | missing aggregate workflow |
| Identity production-ready | **No** | IdP/MFA external; driver env fallback |
| Authorization production-ready | **No** | F-SEC-001 |
| Data integrity | **No** | F-DATA-001 among residuals |
| Observability/on-call | **No** | paging rota external |
| Payments live | **No** | DISABLED foundations |
| Hardware live | **No** | simulator only |
| Commercial activation | **No** | gates open |

**Conclusion:** Not production-ready. Not commercially activatable.
