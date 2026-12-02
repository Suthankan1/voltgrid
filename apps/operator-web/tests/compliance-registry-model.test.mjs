import assert from "node:assert/strict";
import { readFileSync, statSync } from "node:fs";
import { createRequire } from "node:module";
import path from "node:path";
import { test } from "node:test";
import vm from "node:vm";

const require = createRequire(import.meta.url);
const ts = require("typescript");
const srcDir = path.resolve(new URL("../src", import.meta.url).pathname);
const cache = new Map();

function resolveTs(absBaseWithoutExt) {
  for (const ext of [".ts", ".tsx"]) {
    const candidate = `${absBaseWithoutExt}${ext}`;
    if (statSync(candidate, { throwIfNoEntry: false })) return candidate;
  }
  throw new Error(`Unable to resolve ${absBaseWithoutExt}`);
}

function loadModule(relPath) {
  const absPath = path.resolve(srcDir, relPath);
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
  const localRequire = id => {
    if (id.startsWith("./") || id.startsWith("../")) {
      const cleaned = id.replace(/\.tsx?$/, "");
      return loadModule(
        path.relative(srcDir, resolveTs(path.resolve(path.dirname(absPath), cleaned))),
      );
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

const { buildComplianceRegistryModel } = loadModule("lib/compliance-registry-model.ts");

test("empty registry keeps activation withheld", () => {
  const model = buildComplianceRegistryModel({
    state: "live",
    status: {
      counselVerificationMode: "UNVERIFIED_BY_DEFAULT",
      counselVerifiedSourcesPresent: false,
      commercialActivationAllowedByDefault: false,
      registryReadsAllowed: true,
    },
    records: [],
    activation: { allowed: false, reasonCode: "MISSING_AUTHORITY", detail: null },
  });
  assert.equal(model.availability, "empty");
  assert.equal(model.activationAllowed, false);
  assert.equal(model.gate.counselVerifiedSourcesPresent, false);
});

test("live records ignore counsel-verified and activation-allowed echoes", () => {
  const model = buildComplianceRegistryModel({
    state: "live",
    status: {
      counselVerificationMode: "VERIFIED",
      counselVerifiedSourcesPresent: true,
      commercialActivationAllowedByDefault: true,
      registryReadsAllowed: true,
    },
    records: [
      {
        id: "rec-1",
        organizationId: "org",
        siteId: null,
        stationId: null,
        authorityType: "EMSP_LICENSE",
        issuer: "PUCSL",
        evidenceReference: "ev-1",
        legalSourceId: "src-1",
        legalSourceCounselVerified: true,
        effectiveFrom: "2026-01-01",
        expiresAt: null,
        reviewStatus: "ACTIVE",
        reviewerId: null,
        version: 1,
        supersedesId: null,
        createdAt: "2026-12-02T00:00:00Z",
      },
    ],
    activation: { allowed: true, reasonCode: "OK", detail: "should be ignored" },
  });
  assert.equal(model.availability, "live");
  assert.equal(model.recordCount, 1);
  assert.equal(model.activationAllowed, false);
  assert.equal(model.gate.counselVerificationMode, "UNVERIFIED_BY_DEFAULT");
  assert.equal(model.items[0].counselVerifiedHonest, false);
  assert.match(model.activationReason ?? "", /withheld/i);
});
