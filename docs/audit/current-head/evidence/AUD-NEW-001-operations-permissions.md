# AUD-NEW-001 — Operations GraphQL authorization

**Finding** F-SEC-001

**Base** `0b2f9cdf401b0783d7d8cfb26fe94756de9fc3c5`

Operations checks the current organization role returned by Station Service on each authenticated request. It denies access when the response has a missing or unknown role, names a different organization, or cannot be obtained. Every Operations GraphQL query and mutation checks a named permission before accessing application services. Permission denials use the existing Station audit endpoint and return `OPERATIONS_PERMISSION_DENIED` to GraphQL callers.

| Operations capability | Roles in addition to platform administrators, organization owners and organization administrators |
|---|---|
| Organization-wide station status | Operator, technician, support, finance |
| Read and manage tickets | Operator, technician, support |
| Complaint support and intake | Operator, support |
| Read notification status and outbox | Operator, support |
| Manage notification preferences and dispatch | Support |
| Read, evaluate and review fraud flags | Finance |
| Configure fraud rules | — |
| Read maintenance status and alerts | Operator, technician |
| Evaluate and review maintenance alerts | Technician |
| Read SLA analytics | Operator, technician, support, finance |
| Open SLA windows and compute metrics | Operator |

Site hosts require site-level scoping before these organization-wide resolvers can serve them.

The signed HTTP regression tests cover an authorized fraud rule mutation, denial after a role downgrade with the same token, audit submission, and rejection of unknown roles and mismatched organizations from Station. A schema-to-resolver comparison found permission checks on all 33 top-level query and mutation fields.

Local verification with `mvn -o -f services/operations-service/pom.xml test` passed all 162 tests, including the signed HTTP and two-instance membership suites.
