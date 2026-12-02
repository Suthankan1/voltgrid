import assert from "node:assert/strict";
import { mkdtempSync, readFileSync, rmSync, writeFileSync } from "node:fs";
import { tmpdir } from "node:os";
import path from "node:path";
import { spawnSync } from "node:child_process";
import { createRequire } from "node:module";
import { test } from "node:test";
import vm from "node:vm";

const require = createRequire(import.meta.url);
const ts = require("typescript");
const libDir = path.resolve(new URL("../src/lib", import.meta.url).pathname);

function loadAuthStore() {
  const absPath = path.resolve(libDir, "auth-store.ts");
  const source = readFileSync(absPath, "utf8");
  const { outputText } = ts.transpileModule(source, {
    compilerOptions: {
      module: ts.ModuleKind.CommonJS,
      target: ts.ScriptTarget.ES2022,
      esModuleInterop: true,
    },
  });
  const mod = { exports: {} };
  const fn = vm.runInThisContext(`(function(exports, require, module) {\n${outputText}\n})`);
  fn(mod.exports, require, mod);
  return mod.exports;
}

const { createDirectoryAuthStore, createMemoryAuthStore } = loadAuthStore();

test("directory store save updates durable record and rejects missing handles", () => {
  const dir = mkdtempSync(path.join(tmpdir(), "voltgrid-auth-"));
  try {
    const store = createDirectoryAuthStore(8, dir);
    const id = store.create({ expiresAt: Date.now() + 60_000, token: "a" });
    assert.equal(store.save(id, { expiresAt: Date.now() + 60_000, token: "b" }), true);
    assert.equal(store.get(id).token, "b");
    assert.equal(store.save("missing-handle-00000000000000000000000000000000", {
      expiresAt: Date.now() + 60_000,
      token: "c",
    }), false);
  } finally {
    rmSync(dir, { recursive: true, force: true });
  }
});

test("two processes share directory-backed session handles", () => {
  const dir = mkdtempSync(path.join(tmpdir(), "voltgrid-auth-share-"));
  try {
    const parent = createDirectoryAuthStore(8, dir);
    const id = parent.create({
      expiresAt: Date.now() + 120_000,
      token: "shared-token",
      user: { userId: "u-1", activeOrganizationId: "org-1", roles: ["OWNER"] },
    });

    const childScript = `
      const { readFileSync } = require("node:fs");
      const path = require("node:path");
      const ts = require("typescript");
      const abs = ${JSON.stringify(path.resolve(libDir, "auth-store.ts"))};
      const source = readFileSync(abs, "utf8");
      const { outputText } = ts.transpileModule(source, {
        compilerOptions: { module: ts.ModuleKind.CommonJS, target: ts.ScriptTarget.ES2022, esModuleInterop: true },
      });
      const mod = { exports: {} };
      const fn = new Function("exports", "require", "module", outputText);
      fn(mod.exports, require, mod);
      const store = mod.exports.createDirectoryAuthStore(8, ${JSON.stringify(dir)});
      const record = store.get(${JSON.stringify(id)});
      if (!record || record.token !== "shared-token") {
        console.error("missing-or-mismatch");
        process.exit(2);
      }
      store.save(${JSON.stringify(id)}, { ...record, token: "peer-updated" });
      process.exit(0);
    `;

    const child = spawnSync(process.execPath, ["-e", childScript], {
      encoding: "utf8",
      env: process.env,
    });
    assert.equal(child.status, 0, child.stderr || child.stdout);
    assert.equal(parent.get(id).token, "peer-updated");

    parent.delete(id);
    const deleted = spawnSync(process.execPath, ["-e", childScript.replace("shared-token", "peer-updated")], {
      encoding: "utf8",
      env: process.env,
    });
    assert.notEqual(deleted.status, 0);
  } finally {
    rmSync(dir, { recursive: true, force: true });
  }
});

test("memory store remains isolated across instances", () => {
  const a = createMemoryAuthStore(2);
  const id = a.create({ expiresAt: Date.now() + 60_000, token: "local" });
  assert.equal(createMemoryAuthStore(2).get(id), undefined);
});

test("peer logout invalidates durable handle for other processes", () => {
  const dir = mkdtempSync(path.join(tmpdir(), "voltgrid-auth-logout-"));
  try {
    const parent = createDirectoryAuthStore(8, dir);
    const id = parent.create({
      expiresAt: Date.now() + 120_000,
      token: "logout-token",
      user: { userId: "u-logout", activeOrganizationId: "org-1", roles: ["OWNER"] },
    });

    const childScript = `
      const { readFileSync } = require("node:fs");
      const path = require("node:path");
      const ts = require("typescript");
      const abs = ${JSON.stringify(path.resolve(libDir, "auth-store.ts"))};
      const source = readFileSync(abs, "utf8");
      const { outputText } = ts.transpileModule(source, {
        compilerOptions: { module: ts.ModuleKind.CommonJS, target: ts.ScriptTarget.ES2022, esModuleInterop: true },
      });
      const mod = { exports: {} };
      const fn = new Function("exports", "require", "module", outputText);
      fn(mod.exports, require, mod);
      const store = mod.exports.createDirectoryAuthStore(8, ${JSON.stringify(dir)});
      const record = store.get(${JSON.stringify(id)});
      if (record) {
        console.error("logout-still-visible");
        process.exit(2);
      }
      process.exit(0);
    `;

    parent.delete(id);
    const child = spawnSync(process.execPath, ["-e", childScript], {
      encoding: "utf8",
      env: process.env,
    });
    assert.equal(child.status, 0, child.stderr || child.stdout);
    assert.equal(parent.get(id), undefined);
  } finally {
    rmSync(dir, { recursive: true, force: true });
  }
});

test("expired durable records are reclaimed across processes", () => {
  const dir = mkdtempSync(path.join(tmpdir(), "voltgrid-auth-expire-"));
  try {
    const expiredId = "expiredhandle000000000000000000000000000000";
    writeFileSync(
      path.join(dir, `${expiredId}.json`),
      JSON.stringify({ expiresAt: Date.now() - 5_000, token: "stale" }),
      { encoding: "utf8", mode: 0o600 },
    );

    const childScript = `
      const { readFileSync } = require("node:fs");
      const path = require("node:path");
      const ts = require("typescript");
      const abs = ${JSON.stringify(path.resolve(libDir, "auth-store.ts"))};
      const source = readFileSync(abs, "utf8");
      const { outputText } = ts.transpileModule(source, {
        compilerOptions: { module: ts.ModuleKind.CommonJS, target: ts.ScriptTarget.ES2022, esModuleInterop: true },
      });
      const mod = { exports: {} };
      const fn = new Function("exports", "require", "module", outputText);
      fn(mod.exports, require, mod);
      const store = mod.exports.createDirectoryAuthStore(8, ${JSON.stringify(dir)});
      const record = store.get(${JSON.stringify(expiredId)});
      if (record) {
        console.error("expired-still-visible");
        process.exit(2);
      }
      process.exit(0);
    `;

    const child = spawnSync(process.execPath, ["-e", childScript], {
      encoding: "utf8",
      env: process.env,
    });
    assert.equal(child.status, 0, child.stderr || child.stdout);

    const parent = createDirectoryAuthStore(8, dir);
    assert.equal(parent.get(expiredId), undefined);
  } finally {
    rmSync(dir, { recursive: true, force: true });
  }
});

test("directory store rejects create when capacity is exhausted", () => {
  const dir = mkdtempSync(path.join(tmpdir(), "voltgrid-auth-cap-"));
  try {
    const store = createDirectoryAuthStore(1, dir);
    store.create({ expiresAt: Date.now() + 60_000, token: "first" });
    assert.throws(
      () => store.create({ expiresAt: Date.now() + 60_000, token: "second" }),
      /Authentication store is full/,
    );
  } finally {
    rmSync(dir, { recursive: true, force: true });
  }
});
