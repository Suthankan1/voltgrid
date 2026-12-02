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

const policy = loadTs("commissioning-policy.ts");
const { parseCommissioningActivation, parseCommissioningCase } = loadTs("commissioning-api.ts");
const { buildCommissioningModel } = loadTs("commissioning-model.ts");

const sampleCase = {
  id: "case-1",
  organizationId: "org_a",
  siteId: "site-1",
  caseKey: "SITE-1",
  version: 1,
  status: "SUBMITTED",
  capacityKw: 120,
  checklistVersion: "v1",
  technicianUserId: "tech-1",
  reviewerUserId: null,
  rejectionReason: null,
  submittedAt: "2026-12-02T06:00:00Z",
  reviewedAt: null,
  expiresAt: null,
  createdAt: "2026-12-02T05:00:00Z",
  updatedAt: "2026-12-02T06:00:00Z",
  commercialActivationWired: false,
};

test("commercial activation and physical installation stay unwired", () => {
  assert.equal(policy.COMMERCIAL_ACTIVATION_WIRED, false);
  assert.equal(policy.mayClaimCommercialActivationWired(), false);
  assert.equal(policy.mayClaimPhysicalInstallationComplete(), false);
});

test("interpretCommissioningActivation stays fail-closed", () => {
  const suspicious = policy.interpretCommissioningActivation({
    allowed: true,
    reasonCode: "OK",
    detail: "ready",
    commercialActivationWired: true,
  });
  assert.equal(suspicious.commercialActivationWired, false);
  assert.equal(suspicious.physicalInstallationClaimed, false);
  assert.equal(suspicious.commercialModeLabel, "UNWIRED");
});

test("parsers reject malformed commissioning payloads", () => {
  assert.equal(parseCommissioningActivation(null), null);
  assert.equal(parseCommissioningCase({ ...sampleCase, status: "BOGUS" }), null);
  assert.ok(parseCommissioningCase(sampleCase));
});

test("buildCommissioningModel distinguishes unconfigured, unavailable, live", () => {
  assert.equal(
    buildCommissioningModel({
      state: "unconfigured",
      message: "need site",
    }).availability,
    "unconfigured",
  );
  assert.equal(
    buildCommissioningModel({
      state: "unavailable",
      message: "down",
    }).availability,
    "unavailable",
  );
  const live = buildCommissioningModel({
    state: "live",
    siteId: "site-1",
    caseKey: "SITE-1",
    activation: {
      allowed: true,
      reasonCode: "READY",
      detail: "ok",
      commercialActivationWired: true,
    },
    history: [sampleCase, { ...sampleCase, id: "case-2", version: 2, commercialActivationWired: true }],
  });
  assert.equal(live.availability, "live");
  assert.equal(live.gate.commercialActivationWired, false);
  assert.equal(live.history[1].commercialActivationWired, false);
  assert.equal(live.history[1].commercialClaimHonest, false);
});
