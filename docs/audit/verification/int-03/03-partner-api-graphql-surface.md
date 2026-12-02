# INT-03 — Partner API GraphQL surface

- **Refs**: [#61](https://github.com/Suthankan1/voltgrid/issues/61), [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen #61)
- **Builds on**: [02-jpa-partner-api-store.md](02-jpa-partner-api-store.md)

## Change

| Item | Delivery |
|---|---|
| Status query | `partnerApiStatus` — `activationMode=DISABLED` |
| Reads | `partnerApiClients`, `partnerApiClient`, `partnerWebhookSubscriptions` |
| Mutations | `registerSandboxPartnerApiClient`, `registerSandboxPartnerWebhook` |
| Gate | Live partner traffic / webhook delivery stays DISABLED |

## Evidence

```bash
cd services/station-service
./mvnw -Dtest=PartnerApiGraphQlControllerTests test
```

## Not claimed

- Live partner traffic; webhook delivery; closure of #64
