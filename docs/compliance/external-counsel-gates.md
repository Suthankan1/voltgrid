# External counsel gates (post #134/#135 software)

Dated 2026-12-01 (Asia/Colombo). Software foundations for ADM-01 (#17 via #134) and ADM-02 (#18 via #135) are on main. **Commercial activation remains disabled.** Agents must not invent counsel approvals or wire live activation paths until owner/counsel closes the gates below.

## Gate status

| Gate | Software state | External dependency | Blocks |
| --- | --- | --- | --- |
| Legal source verification | Register exists; all rows `UNVERIFIED_BY_COUNSEL`; `UnverifiedLegalSourceRegistry` always returns false | Counsel confirms current Sri Lankan instruments and updates verification status | Any `CommercialActivationGate` allow decision |
| Compliance authority records | Schema + gate deny missing/expired/non-ACTIVE | Counsel-approved synthetic or real authority evidence; reviewer workflow | Commercial operator/station activation |
| Live activation wiring | `CommercialActivationGate` is **not** called from HTTP/GraphQL/OCPP paths | Explicit product decision after counsel | Enabling paid/pilot commercial flows |
| PDPA / retention policy | Field inventory + operational dry-run counts only | Counsel PDPA review; owner retention schedule; no destructive personal-data purge | Consent/export/deletion activation; audit purge |
| Processor / rights runbooks | Not implemented | Counsel + owner | Commercial PII processing claims |

## Phase B rule

Phase B engineering (CORE-02/03/04, AUTH-01, OPS-01) may proceed only when:

1. Implementations stay behind existing capability/auth gates, and
2. No path treats `CommercialActivationGate` as satisfied or counsel-verified, and
3. Product surfaces do not present EMSP/CPO registration or privacy program as approved.

## Agent obligations

1. Do not flip `UNVERIFIED_BY_COUNSEL` or inject a verified `LegalSourceRegistry` bean for production/default profiles.
2. Do not claim closure of #17/#18 until counsel and owner acceptance are recorded.
3. Keep Refs-only for closed engineering issues; leave PRs unmerged unless the user authorizes merge.
