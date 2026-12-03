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
  const localRequire = (id) => {
    if (id === "./auth") return { getAuthHeaders: async () => ({ Authorization: "Bearer fixture" }) };
    return id.startsWith("./") ? loadTs(`${id.slice(2)}.ts`) : require(id);
  };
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

const { getNotificationOutboxSnapshot } = loadTs("notification-outbox-api.ts");
const notice = {
  id: "n1", organizationId: "org-a", recipientSubjectId: "u1", channel: "EMAIL", eventType: "SUPPORT_UPDATE",
  locale: "en", templateKey: "support", payloadRedacted: "{}", status: "SENT_LOCAL", attemptCount: 1,
  lastError: null, createdAt: "2026-12-01", updatedAt: "2026-12-01", remoteDeliveryClaimed: true, paidProviderMode: "LIVE",
};
const disabled = { extensions: { code: "NOTIFICATION_OUTBOX_CURSOR_UNCONFIGURED" } };

function mockOutbox(t, responses) {
  const original = process.env.OPERATIONS_GRAPHQL_URL;
  process.env.OPERATIONS_GRAPHQL_URL = "http://127.0.0.1:4311/graphql";
  const requests = [];
  t.mock.method(globalThis, "fetch", async (_url, options) => {
    requests.push({ ...JSON.parse(options.body), headers: options.headers, cache: options.cache });
    return Response.json(responses.shift() ?? {});
  });
  t.after(() => {
    if (original === undefined) delete process.env.OPERATIONS_GRAPHQL_URL;
    else process.env.OPERATIONS_GRAPHQL_URL = original;
    assert.equal(responses.length, 0);
    for (const request of requests) {
      assert.equal(request.cache, "no-store");
      assert.equal(request.headers.Authorization, "Bearer fixture");
      assert.match(request.query, /query OperatorNotificationOutbox/);
    }
  });
  return requests;
}

test("outbox pages bind the tenant and reject malformed rows, cursors and metadata", async t => {
  const page = (nodes, pageInfo) => ({ data: { notificationOutboxConnection: { nodes, pageInfo } } });
  const info = { hasNextPage: true, endCursor: "outbox.next" };
  const requests = mockOutbox(t, [
    page([notice], info),
    page([{ ...notice, organizationId: "other" }], info),
    page(Array(21).fill(notice), info),
    page([], info),
    page([notice], { ...info, endCursor: "current" }),
    page([notice], { hasNextPage: false, endCursor: null }),
    page([], { hasNextPage: false, endCursor: null }),
  ]);
  assert.equal((await getNotificationOutboxSnapshot(null)).state, "missing");
  for (const cursor of ["", ["one", "two"], "x".repeat(513)]) {
    assert.match((await getNotificationOutboxSnapshot("org-a", cursor)).message, /no longer valid/);
  }
  assert.equal(requests.length, 0);
  const first = await getNotificationOutboxSnapshot("org-a");
  assert.equal(first.nextCursor, "outbox.next");
  assert.equal(first.entries[0].remoteDeliveryClaimed, false);
  assert.equal(first.entries[0].paidProviderMode, "DISABLED");
  for (let i = 0; i < 5; i++) {
    assert.equal((await getNotificationOutboxSnapshot("org-a", "current")).state, "unavailable");
  }
  const empty = await getNotificationOutboxSnapshot("org-a", "current");
  assert.deepEqual(empty.entries, []);
  assert.equal(empty.nextCursor, null);
  assert.equal(requests.length, 7);
  assert.deepEqual(requests[0].variables, { organizationId: "org-a", after: null });
  assert.deepEqual(requests[6].variables, { organizationId: "org-a", after: "current" });
});

test("only a first page with unavailable pagination may load the legacy outbox", async t => {
  const legacy = { data: { notificationOutbox: [notice] } };
  const unknownField = { extensions: { classification: "ValidationError" },
    message: "Validation error (FieldUndefined@[notificationOutboxConnection]) : Field 'notificationOutboxConnection' in type 'Query' is undefined" };
  const denied = { extensions: { code: "OPERATIONS_PERMISSION_DENIED" } };
  const requests = mockOutbox(t, [
    { errors: [disabled] }, legacy,
    { errors: [unknownField] }, legacy,
    { errors: [disabled] },
    { errors: [disabled, denied] },
    { errors: [{ extensions: { code: "BAD_REQUEST" }, message: "Invalid notification outbox cursor" }] },
    { errors: [disabled] }, { data: { notificationOutbox: Array(51).fill(notice) } },
  ]);
  for (let i = 0; i < 2; i++) {
    const bounded = await getNotificationOutboxSnapshot("org-a");
    assert.equal(bounded.limited, true);
    assert.equal(bounded.nextCursor, null);
  }
  assert.match((await getNotificationOutboxSnapshot("org-a", "current")).message, /pagination is unavailable/);
  assert.equal((await getNotificationOutboxSnapshot("org-a")).state, "unavailable");
  assert.match((await getNotificationOutboxSnapshot("org-a", "expired")).message, /no longer valid/);
  assert.equal((await getNotificationOutboxSnapshot("org-a")).state, "unavailable");
  assert.equal(requests.length, 9);
  for (const index of [1, 3, 8]) {
    assert.match(requests[index].query, /notificationOutbox\(/);
    assert.deepEqual(requests[index].variables, { organizationId: "org-a" });
  }
});
