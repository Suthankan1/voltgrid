# PAY-02 Verification

Verification evidence for **PAY-02: Licensed payment gateway** ([Issue #26](https://github.com/Suthankan1/voltgrid/issues/26)).

## Reports

- [01-licensed-gateway-foundation.md](01-licensed-gateway-foundation.md) — Sandbox intents, signed callbacks, `GatewayLiveMode.DISABLED`; no PAN/CVV.
- [02-jpa-persistence.md](02-jpa-persistence.md) — Durable sandbox intent store on V56.
- [03-licensed-gateway-graphql-surface.md](03-licensed-gateway-graphql-surface.md) — GraphQL status/intent/sandbox mutations; live capture DISABLED.
- [04-licensed-gateway-tip-regression.md](04-licensed-gateway-tip-regression.md) — Tip re-verification; sandbox only; no live payments.
- [05-operator-licensed-gateway-ui.md](05-operator-licensed-gateway-ui.md) — Operator `/gateway` chrome (fail-closed).
