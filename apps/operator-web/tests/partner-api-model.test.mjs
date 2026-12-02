import assert from "node:assert/strict";
import { readFileSync } from "node:fs";
import { createRequire } from "node:module";
import path from "node:path";
import { test } from "node:test";
import vm from "node:vm";

const require = createRequire(import.meta.url);
const ts = require("typescript");
const libDir = path.resolve(new URL("../src/lib", import.meta.url).pathname);
const cache = new Map();

function loadTs(relPath) {
  const absPath = path.resolve(libDir, relPath);
  if (cache.has(absPath)) return cache.get(absPath);
  const source = readFileSync(absPath, "utf8");
  const { outputText } = ts.transpileModule(source, {
    compilerOptions: {
      module: ts.ModuleKind.CommonJS,
      target: ts.ScriptTarget.ES2022,
      esModuleInterop: true,
    },
  });
  const mod = { exports: {} };
  cache.set(absPath, mod.exports);
  const localRequire = (id) => {
    if (id === "./auth" || id === "./auth.ts") {
      return { getAuthHeaders: async () => ({}) };
    }
    if (id.startsWith("./") || id.startsWith("../")) {
      const target = path.resolve(path.dirname(absPath), id);
      if (target.endsWith(".mjs")) return require(target);
      return loadTs(path.relative(libDir, `${target}.ts`));
    }
    return require(id);
  };
  vm.runInThisContext(`(function(exports, require, module) {\n${outputText}\n})`)(
    mod.exports,
    localRequire,
    mod,
  );
  cache.set(absPath, mod.exports);
  return mod.exports;
}

const policy = loadTs("partner-api-policy.ts");
const { parsePartnerApiClient, parsePartnerApiStatus, parsePartnerWebhookSubscription } =
  loadTs("partner-api.ts");
const { buildPartnerApiModel } = loadTs("partner-api-model.ts");

const sampleClient = {
  id: "c1",
  organizationId: "org_a",
  clientKeyId: "key-1",
  keyFingerprintSha256: "abc",
  scopes: ["locations:read"],
  quotaPerMinute: 60,
  status: "SANDBOX_READY",
  liveTrafficAuthorized: false,
  note: "sandbox",
  version: 1,
  createdAt: "2026-12-02T06:00:00Z",
  updatedAt: "2026-12-02T06:00:00Z",
};

const sampleWebhook = {
  id: "w1",
  organizationId: "org_a",
  clientId: "c1",
  targetUrl: "https://example.test/hook",
  signingSecretFingerprintSha256: "def",
  eventTypes: ["session.started"],
  status: "SANDBOX_READY",
  liveDeliveryAuthorized: false,
  note: "sandbox hook",
  version: 1,
  createdAt: "2026-12-02T06:00:00Z",
  updatedAt: "2026-12-02T06:00:00Z",
};

test("live partner traffic and webhooks stay disabled", () => {
  assert.equal(policy.PARTNER_API_ACTIVATION_MODE, "DISABLED");
  assert.equal(policy.mayAuthorizeLivePartnerTraffic(), false);
  assert.equal(policy.mayDeliverLiveWebhooks(), false);
});

test("interpretPartnerApiStatus stays fail-closed", () => {
  const suspicious = policy.interpretPartnerApiStatus({
    activationMode: "ENABLED",
    livePartnerTrafficAllowed: true,
    sandboxRegistrationAllowed: true,
    maxQuotaPerMinute: 120,
    allowedScopes: ["locations:read"],
    allowedEvents: ["session.started"],
  });
  assert.equal(suspicious.livePartnerTrafficAllowed, false);
  assert.equal(suspicious.liveWebhookDeliveryAllowed, false);
  assert.equal(suspicious.activationModeLabel, "DISABLED");
  assert.equal(suspicious.sandboxRegistrationAllowed, true);
});

test("parsers and model withhold live claims", () => {
  assert.equal(parsePartnerApiStatus(null), null);
  assert.ok(parsePartnerApiClient(sampleClient));
  assert.ok(parsePartnerWebhookSubscription(sampleWebhook));
  const live = buildPartnerApiModel({
    state: "live",
    status: {
      activationMode: "DISABLED",
      livePartnerTrafficAllowed: false,
      sandboxRegistrationAllowed: true,
      maxQuotaPerMinute: 60,
      allowedScopes: ["locations:read"],
      allowedEvents: ["session.started"],
    },
    clients: [{ ...sampleClient, liveTrafficAuthorized: true }],
    webhooks: [{ ...sampleWebhook, liveDeliveryAuthorized: true }],
  });
  assert.equal(live.availability, "live");
  assert.equal(live.clients[0].liveTrafficAuthorized, false);
  assert.equal(live.clients[0].liveClaimHonest, false);
  assert.equal(live.webhooks[0].liveDeliveryAuthorized, false);
  assert.equal(live.webhooks[0].liveClaimHonest, false);
});
