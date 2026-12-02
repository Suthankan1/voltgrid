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
  const localRequire = (id) => {
    if (id.startsWith("./") || id.startsWith("../")) {
      const target = path.resolve(path.dirname(absPath), id);
      return loadModule(path.relative(srcDir, resolveTs(target)));
    }
    return require(id);
  };
  const fn = vm.runInThisContext(`(function(exports, require, module) {\n${outputText}\n})`);
  fn(mod.exports, localRequire, mod);
  cache.set(absPath, mod.exports);
  return mod.exports;
}

const policy = loadModule("lib/discovery-list-policy.ts");

test("map tiles stay disabled even when payload claims ENABLED", () => {
  assert.equal(policy.currentMapProviderMode(), "DISABLED");
  assert.equal(policy.mayRenderLicensedMapTiles("ENABLED"), false);
  assert.equal(policy.mayRenderLicensedMapTiles("DISABLED"), false);
});

test("STALE and UNKNOWN never count as definitive free capacity", () => {
  assert.equal(policy.isDefinitiveFreeCapacity("AVAILABLE"), true);
  assert.equal(policy.isDefinitiveFreeCapacity("STALE"), false);
  assert.equal(policy.isDefinitiveFreeCapacity("UNKNOWN"), false);
  assert.equal(policy.isDefinitiveFreeCapacity(null), false);
});

test("interpretDiscoveredSitePage stays fail-closed for map and free capacity", () => {
  const honest = policy.interpretDiscoveredSitePage({
    mapProviderMode: "DISABLED",
    content: [
      { siteId: "site-1", name: "Harbor", availability: "AVAILABLE" },
      { siteId: "site-2", name: "Depot", availability: "STALE" },
      { siteId: "site-3", name: "Unknown Lot", availability: "UNKNOWN" },
    ],
  });
  assert.equal(honest.mayShowMapTiles, false);
  assert.equal(honest.definitiveFreeCount, 1);
  assert.equal(honest.sites.length, 3);

  const suspicious = policy.interpretDiscoveredSitePage({
    mapProviderMode: "LIVE_TILES_ENABLED",
    content: [{ siteId: "site-9", name: "Trap", availability: "AVAILABLE" }],
  });
  assert.equal(suspicious.mayShowMapTiles, false);
  assert.equal(suspicious.definitiveFreeCount, 0);
  assert.match(suspicious.detail, /DISABLED/);
});
