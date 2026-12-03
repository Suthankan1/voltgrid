import assert from "node:assert/strict";
import { readFileSync, readdirSync, statSync } from "node:fs";
import { createRequire } from "node:module";
import path from "node:path";
import { afterEach, test } from "node:test";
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
      const target = path.resolve(path.dirname(absPath), cleaned);
      return loadModule(path.relative(srcDir, resolveTs(target)));
    }
    return require(id);
  };
  const fn = vm.runInThisContext(`(function(exports, require, module) {\n${outputText}\n})`);
  fn(mod.exports, localRequire, mod);
  cache.set(absPath, mod.exports);
  return mod.exports;
}

const originalFetch = globalThis.fetch;
const envKeys = ["STATION_GRAPHQL_URL", "STATION_GRAPHQL_AUTHORIZATION", "DRIVER_ORGANIZATION_ID"];
const originals = Object.fromEntries(envKeys.map(k => [k, process.env[k]]));

afterEach(() => {
  globalThis.fetch = originalFetch;
  for (const key of envKeys) {
    if (originals[key] === undefined) delete process.env[key];
    else process.env[key] = originals[key];
  }
});

test("lib sources never read STATION_GRAPHQL_AUTHORIZATION at runtime", () => {
  const libDir = path.join(srcDir, "lib");
  const files = readdirSync(libDir).filter(name => name.endsWith(".ts"));
  for (const name of files) {
    const source = readFileSync(path.join(libDir, name), "utf8");
    const runtimeReads = source
      .split("\n")
      .filter(line => !line.trim().startsWith("//") && !line.trim().startsWith("*"))
      .filter(line => /process\.env\??\.STATION_GRAPHQL_AUTHORIZATION/.test(line));
    assert.deepEqual(runtimeReads, [], `${name} still reads STATION_GRAPHQL_AUTHORIZATION`);
  }
});

test("app pages never fall back to DRIVER_ORGANIZATION_ID env", () => {
  const appDir = path.join(srcDir, "app");
  const stack = [appDir];
  while (stack.length) {
    const dir = stack.pop();
    for (const entry of readdirSync(dir, { withFileTypes: true })) {
      const full = path.join(dir, entry.name);
      if (entry.isDirectory()) stack.push(full);
      else if (entry.name.endsWith(".tsx") || entry.name.endsWith(".ts")) {
        const source = readFileSync(full, "utf8");
        assert.equal(
          /process\.env\.DRIVER_ORGANIZATION_ID/.test(source),
          false,
          `${path.relative(srcDir, full)} still uses DRIVER_ORGANIZATION_ID env`,
        );
      }
    }
  }
});

test("env Bearer without session headers is not attached to private vehicle fetch", async () => {
  process.env.STATION_GRAPHQL_URL = "http://localhost:8080/graphql";
  process.env.STATION_GRAPHQL_AUTHORIZATION = "Bearer env-secret";
  process.env.DRIVER_ORGANIZATION_ID = "env-org";

  let seenHeaders = null;
  globalThis.fetch = async (_url, options) => {
    seenHeaders = options.headers;
    return Response.json({
      data: {
        vehicleCatalogueStatus: {
          catalogueMode: "UNVERIFIED_ONLY",
          verifiedCataloguePromotionEnabled: false,
          chargeCurveClaimAllowed: false,
          arrivalRangeClaimAllowed: false,
        },
        driverVehicles: [],
      },
    });
  };

  const api = loadModule("lib/driver-vehicle-api.ts");
  const withoutOrg = await api.getDriverVehicles({});
  assert.equal(withoutOrg.state, "unconfigured");
  assert.equal(seenHeaders, null);

  const withOrgOnly = await api.getDriverVehicles({ organizationId: "org-1" });
  assert.ok(["empty", "live"].includes(withOrgOnly.state));
  assert.ok(seenHeaders);
  assert.equal(seenHeaders.Authorization, undefined);

  const withSession = await api.getDriverVehicles({
    organizationId: "org-1",
    authHeaders: { Authorization: "Bearer session-token", "X-Tenant-Id": "org-1" },
  });
  assert.ok(["empty", "live"].includes(withSession.state));
  assert.equal(seenHeaders.Authorization, "Bearer session-token");
  assert.equal(seenHeaders["X-Tenant-Id"], "org-1");
});

test("history fetch ignores env authorization when authHeaders omitted", async () => {
  process.env.STATION_GRAPHQL_URL = "http://localhost:8080/graphql";
  process.env.STATION_GRAPHQL_AUTHORIZATION = "Bearer env-secret";

  let seenHeaders = null;
  globalThis.fetch = async (_url, options) => {
    seenHeaders = options.headers;
    return Response.json({
      data: {
        driverChargingHistory: {
          items: [],
          page: 0,
          size: 20,
          totalElements: 0,
          totalPages: 0,
          exportAllowed: false,
        },
      },
    });
  };

  const api = loadModule("lib/driver-history-api.ts");
  await api.getDriverChargingHistory({ organizationId: "org-1" });
  assert.ok(seenHeaders);
  assert.equal(seenHeaders.Authorization, undefined);
});


test("accessibility survey requests fail closed with a bounded private transport", async () => {
  process.env.STATION_GRAPHQL_URL = "https://station.example.test/graphql";
  let request;
  globalThis.fetch = async (_url, options) => {
    request = options;
    throw new DOMException("internal timeout", "TimeoutError");
  };
  const api = loadModule("lib/accessibility-survey-api.ts");
  const result = await api.getAccessibilitySurveySnapshot({
    organizationId: "fixture",
    authHeaders: { Authorization: "Bearer fixture-user", "X-Tenant-Id": "fixture" },
  });
  assert.equal(request.redirect, "error");
  assert.equal(request.cache, "no-store");
  assert.ok(request.signal instanceof AbortSignal);
  assert.equal(result.state, "unavailable");
  assert.equal(result.message, "Accessibility data could not be loaded.");
});
