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
    compilerOptions: { module: ts.ModuleKind.CommonJS, target: ts.ScriptTarget.ES2022, esModuleInterop: true },
  });
  const mod = { exports: {} };
  cache.set(absPath, mod.exports);
  const localRequire = (id) => (id.startsWith("./") ? loadTs(`${id.slice(2)}.ts`) : require(id));
  const fn = vm.runInThisContext(`(function(exports, require, module) {\n${outputText}\n})`);
  fn(mod.exports, localRequire, mod);
  cache.set(absPath, mod.exports);
  return mod.exports;
}

const policy = loadTs("notification-outbox-policy.ts");

test("interpretNotificationProviderStatus stays fail-closed", () => {
  const honest = policy.interpretNotificationProviderStatus({
    paidProviderMode: "DISABLED", paidProviderEnabled: false, remoteDeliveryClaimAllowed: false,
  });
  assert.equal(honest.paidProviderEnabled, false);
  const suspicious = policy.interpretNotificationProviderStatus({
    paidProviderMode: "LIVE", paidProviderEnabled: true, remoteDeliveryClaimAllowed: true,
  });
  assert.equal(suspicious.paidProviderEnabled, false);
  assert.equal(suspicious.remoteDeliveryClaimAllowed, false);
  assert.equal(suspicious.status.paidProviderMode, "DISABLED");
  assert.match(suspicious.detail, /DISABLED/);
});

test("normalizeNotificationOutboxEntry clears remote delivery claim", () => {
  const row = policy.normalizeNotificationOutboxEntry({
    id: "n1", organizationId: "org", recipientSubjectId: "u1", channel: "EMAIL",
    eventType: "SUPPORT_UPDATE", locale: "en", templateKey: "t", payloadRedacted: "{}",
    status: "SENT_LOCAL", attemptCount: 1, lastError: null, createdAt: "t", updatedAt: "t",
    remoteDeliveryClaimed: true, paidProviderMode: "LIVE",
  });
  assert.equal(row.remoteDeliveryClaimed, false);
  assert.equal(row.paidProviderMode, "DISABLED");
});
