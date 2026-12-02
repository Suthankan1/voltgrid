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

const policy = loadTs("fraud-risk-policy.ts");
const { parseFraudRiskFlag, parseFraudRiskStatus } = loadTs("fraud-risk-api.ts");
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
