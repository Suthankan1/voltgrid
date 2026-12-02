import assert from "node:assert/strict";
import { test } from "node:test";
import { oidcConfigured, readOidcConfig } from "../src/lib/oidc-config.mjs";

const config = {
  DRIVER_WEB_ORIGIN: "https://driver.example.test",
  OIDC_ISSUER: "https://identity.example.test/realms/drivers",
  OIDC_CLIENT_ID: "fixture-driver",
  OIDC_CLIENT_SECRET: "fixture-client-value",
  OIDC_AUDIENCE: "voltgrid-api",
};

test("OIDC startup accepts secure HTTPS configuration and explicit loopback fixtures", () => {
  assert.equal(readOidcConfig(config).local, false);
  assert.equal(
    readOidcConfig({
      ...config,
      DRIVER_WEB_ORIGIN: "http://127.0.0.1:4320",
      OIDC_ISSUER: "http://127.0.0.1:8180/realms/fixture",
      OIDC_LOCAL_HTTP: "true",
    }).local,
    true,
  );
  assert.equal(oidcConfigured(config), true);
});

for (const [name, value, expected] of [
  ...Object.keys(config).map((name) => [name, "", new RegExp(name)]),
  ["DRIVER_WEB_ORIGIN", "https://driver.example.test/path", /must be an origin/],
  ["DRIVER_WEB_ORIGIN", "http://driver.example.test", /HTTPS/],
  ["OIDC_ISSUER", "http://identity.example.test", /HTTPS/],
  [
    "OIDC_ISSUER",
    "https://identity.example.test/.well-known/openid-configuration",
    /issuer identifier/,
  ],
  ["OIDC_AUDIENCE", "fixture-driver", /must differ/],
  ["OIDC_LOCAL_HTTP", "true", /requires a loopback/],
  ["NEXT_PUBLIC_AUTH_DISABLED", "true", /cannot be disabled/],
]) {
  test("OIDC startup rejects " + name + " (" + expected.source + ")", () => {
    assert.throws(() => readOidcConfig({ ...config, [name]: value }), expected);
  });
}

test("oidcConfigured is false when driver origin is missing", () => {
  assert.equal(oidcConfigured({ ...config, DRIVER_WEB_ORIGIN: "" }), false);
});
