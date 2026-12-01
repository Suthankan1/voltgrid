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
    compilerOptions: { module: ts.ModuleKind.CommonJS, target: ts.ScriptTarget.ES2022, esModuleInterop: true },
  });
  const mod = { exports: {} };
  cache.set(absPath, mod.exports);
  const localRequire = (id) => {
    if (id.startsWith("./") || id.startsWith("../")) {
      return loadModule(path.relative(srcDir, resolveTs(path.resolve(path.dirname(absPath), id))));
    }
    return require(id);
  };
  vm.runInThisContext(`(function(exports, require, module) {\n${outputText}\n})`)(mod.exports, localRequire, mod);
  cache.set(absPath, mod.exports);
  return mod.exports;
}

const policy = loadModule("lib/support-complaint-policy.ts");

test("complaint SLA and messaging stay disabled", () => {
  assert.equal(policy.mayDisplayComplaintSlaTimers(), false);
  assert.equal(policy.maySendComplaintMessages(), false);
});

test("attachment policy rejects unsafe files", () => {
  assert.equal(
    policy.isAttachmentAllowed({ fileName: "ok.pdf", contentType: "application/pdf", sizeBytes: 100 }),
    true
  );
  assert.equal(
    policy.isAttachmentAllowed({ fileName: "bad.exe", contentType: "application/pdf", sizeBytes: 100 }),
    false
  );
});

test("draft uses support reference without inventing SLA copy", () => {
  const draft = policy.buildComplaintDraft({ supportReference: "VG-R-1" });
  assert.equal(draft.contextReference, "VG-R-1");
  assert.equal(draft.subjectHint, "complaint.fileComplaint");
});
