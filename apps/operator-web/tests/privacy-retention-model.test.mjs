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

const { buildPrivacyRetentionModel } = loadModule("lib/privacy-retention-model.ts");

test("live dry-run keeps purge disabled and rowsDeleted false", () => {
  const model = buildPrivacyRetentionModel({
    state: "live",
    status: {
      counselVerificationMode: "VERIFIED",
      destructivePersonalDataPurgeAllowed: true,
      dryRunAllowed: true,
      inventoryDocumented: true,
    },
    dryRun: {
      organizationId: "org",
      dataset: "PUBLISHED_OUTBOX_EVENTS",
      retentionWindowHours: 720,
      candidateCount: 3,
      rowsDeleted: true,
      note: "should stay count-only",
    },
  });
  assert.equal(model.availability, "live");
  assert.equal(model.gate.counselVerificationMode, "UNVERIFIED_BY_COUNSEL");
  assert.equal(model.gate.destructivePersonalDataPurgeAllowed, false);
  assert.equal(model.dryRun.candidateCount, 3);
  assert.equal(model.dryRun.rowsDeletedClaim, true);
  assert.equal(model.dryRun.rowsDeletedHonest, false);
});

test("unavailable snapshot withholds dry-run", () => {
  const model = buildPrivacyRetentionModel({
    state: "unavailable",
    message: "Station API is not configured.",
  });
  assert.equal(model.availability, "unavailable");
  assert.equal(model.dryRun, null);
  assert.equal(model.gate.destructivePersonalDataPurgeAllowed, false);
});
