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
      return { getAuthHeaders: async () => ({ Authorization: "Bearer fixture" }) };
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

const policy = loadTs("fraud-risk-policy.ts");
const { getFraudRiskSnapshot, parseFraudRiskFlag, parseFraudRiskStatus } = loadTs("fraud-risk-api.ts");
const { buildFraudRiskModel } = loadTs("fraud-risk-model.ts");

const sampleFlag = {
  id: "frf-1",
  organizationId: "org_a",
  ruleId: "rule-1",
  signalType: "DUPLICATE_START",
  subjectType: "SESSION",
  subjectId: "TX-1",
  operationRef: "op-1",
  explanation: "Duplicate start detected",
  evidenceRedacted: "[REDACTED]",
  reviewStatus: "QUEUED",
  reviewerUserId: null,
  reviewDecision: null,
  reviewNote: null,
  createdAt: "2026-12-02T06:00:00Z",
  reviewedAt: null,
  adverseActionApplied: false,
};

test("interpretFraudRiskStatus stays fail-closed", () => {
  assert.equal(policy.mayApplyAutomaticAdverseAction(), false);
  const suspicious = policy.interpretFraudRiskStatus({
    adverseActionMode: "ENABLED",
    adverseActionAllowed: true,
    manualReviewRequired: false,
  });
  assert.equal(suspicious.adverseActionAllowed, false);
  assert.equal(suspicious.manualReviewRequired, true);
  assert.equal(suspicious.adverseModeLabel, "DISABLED");
});

test("parsers reject malformed fraud payloads", () => {
  assert.equal(parseFraudRiskStatus(null), null);
  assert.equal(parseFraudRiskFlag({ ...sampleFlag, signalType: "UNKNOWN" }), null);
  assert.ok(parseFraudRiskFlag(sampleFlag));
});

test("buildFraudRiskModel distinguishes unavailable, empty, live", () => {
  assert.equal(
    buildFraudRiskModel({ state: "unavailable", message: "down" }).availability,
    "unavailable",
  );
  assert.equal(
    buildFraudRiskModel({
      state: "live",
      status: {
        adverseActionMode: "DISABLED",
        adverseActionAllowed: false,
        manualReviewRequired: true,
      },
      flags: [],
    }).availability,
    "empty",
  );
  const live = buildFraudRiskModel({
    state: "live",
    status: {
      adverseActionMode: "DISABLED",
      adverseActionAllowed: false,
      manualReviewRequired: true,
    },
    flags: [sampleFlag, { ...sampleFlag, id: "frf-2", reviewStatus: "IN_REVIEW", adverseActionApplied: true }],
  });
  assert.equal(live.availability, "live");
  assert.equal(live.queuedCount, 1);
  assert.equal(live.items[1].adverseActionClaimHonest, false);
});

const riskStatus = { adverseActionMode: "DISABLED", adverseActionAllowed: false, manualReviewRequired: true };
const disabledCursor = { extensions: { code: "FRAUD_RISK_QUEUE_CURSOR_UNCONFIGURED" } };

function mockRisk(t, responses) {
  const original = process.env.OPERATIONS_GRAPHQL_URL;
  process.env.OPERATIONS_GRAPHQL_URL = "http://127.0.0.1:4311/graphql";
  const requests = [];
  t.mock.method(globalThis, "fetch", async (_url, options) => {
    assert.equal(options.cache, "no-store");
    assert.equal(options.headers.Authorization, "Bearer fixture");
    assert.ok(responses.length, "unexpected request");
    requests.push(JSON.parse(options.body));
    return Response.json(responses.shift());
  });
  t.after(() => {
    if (original === undefined) delete process.env.OPERATIONS_GRAPHQL_URL;
    else process.env.OPERATIONS_GRAPHQL_URL = original;
    assert.equal(responses.length, 0);
  });
  return requests;
}

test("risk pages validate the active tenant, queued status, row limit and page metadata", async t => {
  const info = { hasNextPage: true, endCursor: "risk.next" };
  const page = (nodes, pageInfo) => ({ data: {
    fraudRiskStatus: riskStatus, fraudRiskQueueConnection: { nodes, pageInfo },
  } });
  const requests = mockRisk(t, [
    page([sampleFlag], info),
    page([{ ...sampleFlag, reviewStatus: "CONFIRMED" }], info),
    page([{ ...sampleFlag, organizationId: "org_other" }], info),
    page(Array(21).fill(sampleFlag), info),
    page([sampleFlag], { ...info, endCursor: "current" }),
    page([], info),
    page([], { hasNextPage: false, endCursor: null }),
  ]);
  assert.equal((await getFraudRiskSnapshot(null)).state, "unavailable");
  for (const cursor of ["", ["one", "two"], "x".repeat(513)]) {
    assert.match((await getFraudRiskSnapshot("org_a", undefined, cursor)).message, /no longer valid/);
  }
  assert.equal(requests.length, 0);
  const initial = await getFraudRiskSnapshot("org_a");
  assert.equal(initial.nextCursor, "risk.next");
  assert.equal(initial.flags[0].evidenceRedacted, "[REDACTED]");
  for (let i = 0; i < 5; i++) {
    assert.equal((await getFraudRiskSnapshot("org_a", undefined, "current")).state, "unavailable");
  }
  const empty = await getFraudRiskSnapshot("org_a", undefined, "current");
  assert.deepEqual(empty.flags, []);
  assert.equal(empty.nextCursor, null);
  assert.deepEqual(requests[0].variables, { organizationId: "org_a", first: 20, after: null });
  assert.deepEqual(requests[6].variables, { organizationId: "org_a", first: 20, after: "current" });
});

test("only an initial risk queue request with unavailable pagination may load the bounded legacy list", async t => {
  const legacy = nodes => ({ data: { fraudRiskStatus: riskStatus, fraudRiskQueue: nodes } });
  const unknownField = { extensions: { classification: "ValidationError" },
    message: "Validation error (FieldUndefined@[fraudRiskQueueConnection])" };
  const denied = { extensions: { code: "OPERATIONS_PERMISSION_DENIED" } };
  const requests = mockRisk(t, [
    { errors: [disabledCursor] }, legacy([sampleFlag]),
    { errors: [unknownField] }, legacy([sampleFlag]),
    { errors: [disabledCursor] },
    { errors: [disabledCursor, denied] },
    { errors: [{ extensions: { code: "BAD_REQUEST" }, message: "Invalid fraud risk queue cursor" }] },
    { errors: [disabledCursor] }, legacy(Array(51).fill(sampleFlag)),
  ]);
  for (let i = 0; i < 2; i++) {
    const bounded = await getFraudRiskSnapshot("org_a");
    assert.equal(bounded.limited, true);
    assert.equal(bounded.nextCursor, null);
  }
  assert.match((await getFraudRiskSnapshot("org_a", undefined, "current")).message, /pagination is unavailable/);
  assert.equal((await getFraudRiskSnapshot("org_a")).state, "unavailable");
  assert.match((await getFraudRiskSnapshot("org_a", undefined, "expired")).message, /no longer valid/);
  assert.equal((await getFraudRiskSnapshot("org_a")).state, "unavailable");
  assert.equal(requests[1].variables.first, 50);
  assert.deepEqual(requests.map(request => request.query.includes("OperatorFraudRiskQueueLegacy")),
    [false, true, false, true, false, false, false, false, true]);
});

test("existing custom queue sizes retain their clamp and their legacy bound", async t => {
  const info = { hasNextPage: false, endCursor: "one" };
  const requests = mockRisk(t, [
    { data: { fraudRiskStatus: riskStatus, fraudRiskQueueConnection: { nodes: [sampleFlag], pageInfo: info } } },
    { errors: [disabledCursor] },
    { data: { fraudRiskStatus: riskStatus, fraudRiskQueue: [sampleFlag] } },
  ]);
  assert.equal((await getFraudRiskSnapshot("org_a", 1.5)).state, "unavailable");
  assert.equal((await getFraudRiskSnapshot("org_a", 200)).state, "live");
  assert.equal((await getFraudRiskSnapshot("org_a", 0)).limited, true);
  assert.deepEqual(requests.map(request => request.variables.first), [50, 1, 1]);
});
