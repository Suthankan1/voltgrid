# PAY-06 refund GraphQL surface

Dated 2026-12-01 (Asia/Colombo). Product surface slice for [#25](https://github.com/Suthankan1/voltgrid/issues/25) / [#64](https://github.com/Suthankan1/voltgrid/issues/64).

## Scope

1. GraphQL `refundProviderStatus`, `refundRequests`, `refundRequest`.
2. Mutation `requestRefund` for local ISSUED-receipt refunds.
3. `providerPayoutStatus` stays `DISABLED`; `fundsTransferred` stays false.

## Evidence

```bash
cd services/station-service
./mvnw -Dtest=RefundGraphQlControllerTests,RefundRequestServiceTests test
# BUILD SUCCESS
```

## Not claimed

- Licensed provider payout / chargeback workflows
- Closure of #25 / #64
- Partner/OCPI/payment enablement
