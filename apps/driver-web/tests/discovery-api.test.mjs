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
    if (id.startsWith("./") || id.startsWith("../")) {
      const target = path.resolve(path.dirname(absPath), id);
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

const api = loadTs("discovery-api.ts");

test("resolveDiscoveryViewport uses documented default when env unset", () => {
  const viewport = api.resolveDiscoveryViewport();
  assert.equal(typeof viewport.southLat, "number");
  assert.equal(typeof viewport.westLng, "number");
  assert.equal(typeof viewport.northLat, "number");
  assert.equal(typeof viewport.eastLng, "number");
  assert.ok(viewport.northLat > viewport.southLat);
  assert.ok(viewport.eastLng > viewport.westLng);
});

test("getDiscoverSites fails closed without org or endpoint", async () => {
  const missingOrg = await api.getDiscoverSites({});
  assert.equal(missingOrg.state, "unavailable");
  assert.match(missingOrg.message, /Organization/i);

  const previous = process.env.STATION_GRAPHQL_URL;
  delete process.env.STATION_GRAPHQL_URL;
  const missingEndpoint = await api.getDiscoverSites({ organizationId: "org_a" });
  assert.equal(missingEndpoint.state, "unavailable");
  assert.match(missingEndpoint.message, /not configured/i);
  if (previous === undefined) {
    delete process.env.STATION_GRAPHQL_URL;
  } else {
    process.env.STATION_GRAPHQL_URL = previous;
  }
});
