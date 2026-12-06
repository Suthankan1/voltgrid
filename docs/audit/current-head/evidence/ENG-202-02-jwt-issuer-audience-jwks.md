# ENG-202-02 — Issuer / audience / JWKS validation negatives

**Task:** ENG-202-02 / [#579](https://github.com/Suthankan1/voltgrid/issues/579)
**Observation UTC:** 2026-12-06T06:25:00Z
**Audited main:** `eef16ef74ce6ae3ce4113860c4e40a3ade143962`
**Classification:** VERIFY → ALREADY_VERIFIED (added Station nbf + typ negatives; Ops JWKS rotation already present)

## Acceptance

Add or verify negative tests for wrong issuer, audience, signature, expiry, not-before and key rotation.

## Source

- Station/Ops `JwtTokenValidator`: `JwtTimestampValidator` (clock skew 30s → covers nbf/exp), `JwtIssuerValidator`, audience contains check, `typ=Bearer`, required `sub`/`exp`; production decoder uses JWKS RS256.
- Ops `KeycloakAccessTokenPolicyTests`: live local JWKS HTTP server; replacement key rotation; outage cache + recover.

## Tests executed

| Suite | Counts |
| --- | --- |
| Station `JwtTokenValidatorTests` | **9/0/0** (added `shouldRejectTokenBeforeNotBefore`, `shouldRejectTokenWithWrongTyp`) |
| Ops `KeycloakAccessTokenPolicyTests` | **7/0/0** (typ matrix, JWKS rotation, outage/cache) |

```sh
cd services/station-service && ./mvnw -Dtest=JwtTokenValidatorTests test
cd services/operations-service && ./mvnw -Dtest=KeycloakAccessTokenPolicyTests test
```

### Negative matrix

| Case | Station unit | Ops JWKS policy |
| --- | --- | --- |
| Valid iss/aud/sig | ✓ | ✓ |
| Wrong signature/key | ✓ | ✓ (old kid after rotation) |
| Wrong issuer | ✓ | (decoder config) |
| Wrong audience | ✓ | (decoder config) |
| Expired | ✓ | ✓ |
| Not-before (future nbf) | ✓ (new) | via timestamp validator |
| Wrong/missing typ | ✓ (new) | ✓ parameterized |
| Malformed / null / blank | ✓ | — |
| Static dev bypass | ✓ | — |
| JWKS key rotation | HMAC fixture | ✓ replacement kid |
| JWKS outage + recover | — | ✓ |

## Limitations

- Station unit fixture uses HMAC decoder for isolations; production path is JWKS RS256 (Ops IT covers JWKS plane).
- HTTP acceptance suites (`StationJwtHttpAcceptanceTests`, `OperationsJwtHttpAcceptanceTests`) remain complementary end-to-end evidence.
- Shared tracker deferred.

## Hosted CI note (transient)

Post-#1186 tip CI saw unrelated Authorization Flow E2E failure (`Port 8082 was already in use`) and Authorization image scan Maven Central `429 Too Many Requests`. Classified transient infrastructure; re-triggered without product changes.
