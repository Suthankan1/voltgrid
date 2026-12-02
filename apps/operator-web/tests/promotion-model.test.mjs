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

const { buildPromotionModel } = loadModule("lib/promotion-model.ts");

test("empty rules keep live apply disabled", () => {
  const model = buildPromotionModel({
    state: "live",
    status: {
      applicationMode: "DISABLED",
      liveApplicationAllowed: false,
      sandboxPublishAllowed: true,
      historicBillMutationAllowed: false,
    },
    rules: [],
  });
  assert.equal(model.availability, "empty");
  assert.equal(model.gate.liveApplicationAllowed, false);
});

test("live rules ignore authorized application echoes", () => {
  const model = buildPromotionModel({
    state: "live",
    status: {
      applicationMode: "ENABLED",
      liveApplicationAllowed: true,
      sandboxPublishAllowed: true,
      historicBillMutationAllowed: true,
    },
    rules: [
      {
        id: "rule-1",
        organizationId: "org",
        siteId: null,
        kind: "PERCENT_DISCOUNT",
        disclosureText: "10% off peak",
        percentOff: "10",
        effectiveFrom: "2026-12-01",
        effectiveTo: null,
        status: "PUBLISHED_SANDBOX",
        liveApplicationAuthorized: true,
        note: "sandbox",
        version: 1,
        createdAt: "2026-12-02T00:00:00Z",
        updatedAt: "2026-12-02T00:00:00Z",
      },
    ],
  });
  assert.equal(model.availability, "live");
  assert.equal(model.ruleCount, 1);
  assert.equal(model.gate.applicationMode, "DISABLED");
  assert.equal(model.items[0].liveApplicationAuthorizedHonest, false);
  assert.equal(model.items[0].disclosureOk, true);
});
