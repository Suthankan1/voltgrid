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

const routes = loadModule("lib/driver-routes.ts");
const gates = loadModule("lib/driver-feature-gates.ts");
const offline = loadModule("lib/offline-shell-policy.ts");
const manifest = loadModule("lib/driver-manifest.ts");

test("feature gates keep live charging and payments disabled", () => {
  assert.equal(gates.isFeatureEnabled("liveRemoteStartStop"), false);
  assert.equal(gates.isFeatureEnabled("licensedPaymentCapture"), false);
  assert.equal(gates.isFeatureEnabled("licensedMapTiles"), false);
  assert.equal(gates.isFeatureEnabled("offlineSensitiveFinancialCache"), false);
  assert.doesNotThrow(() => gates.assertLiveActionsDisabled());
});

test("shell nav covers discovery through support without live actions", () => {
  assert.doesNotThrow(() => routes.assertNoLiveNavActions());
  const ids = routes.DRIVER_NAV_ITEMS.map((item) => item.id);
  assert.ok(ids.includes("discover"));
  assert.ok(ids.includes("qr"));
  assert.ok(ids.includes("session"));
  assert.ok(ids.includes("history"));
  assert.ok(ids.includes("reservations"));
  assert.ok(ids.includes("language"));
  assert.ok(ids.includes("waitlist"));
  assert.ok(ids.includes("route"));
  assert.ok(ids.includes("micromobility"));
  assert.ok(ids.includes("accessibility"));
  assert.ok(ids.includes("support"));
  assert.ok(ids.includes("payment"));
  assert.ok(ids.includes("vehicles"));
  assert.equal(routes.isPaymentRouteEnabled(), false);
  assert.equal(routes.resolveDriverRoute("/vehicles")?.id, "vehicles");
  assert.equal(routes.resolveDriverRoute("/discover")?.id, "discover");
  assert.equal(routes.resolveDriverRoute("/reservations")?.id, "reservations");
  assert.equal(routes.resolveDriverRoute("/language")?.id, "language");
  assert.equal(routes.resolveDriverRoute("/waitlist")?.id, "waitlist");
  assert.equal(routes.resolveDriverRoute("/route")?.id, "route");
  assert.equal(routes.resolveDriverRoute("/micromobility")?.id, "micromobility");
  assert.equal(routes.resolveDriverRoute("/accessibility")?.id, "accessibility");
  assert.equal(routes.resolveDriverRoute("/chargers/CP-1")?.id, "charger");
  assert.ok(routes.primaryNavItems().every((item) => item.primary));
  assert.equal(routes.resolveDriverRoute("/reservations")?.primary, false);
  assert.equal(routes.resolveDriverRoute("/language")?.primary, false);
  assert.equal(routes.resolveDriverRoute("/waitlist")?.primary, false);
  assert.equal(routes.resolveDriverRoute("/route")?.primary, false);
  assert.equal(routes.resolveDriverRoute("/micromobility")?.primary, false);
  assert.equal(routes.resolveDriverRoute("/accessibility")?.primary, false);
});

test("offline policy never caches financial data or claims availability", () => {
  assert.equal(offline.mayCacheOffline("shell-static"), true);
  assert.equal(offline.mayCacheOffline("discovery-metadata"), true);
  assert.equal(offline.mayCacheOffline("financial"), false);
  assert.equal(offline.offlineAvailabilityClaimAllowed(), false);
});

test("installable manifest starts at discover and stays standalone", () => {
  const model = manifest.buildDriverManifest();
  assert.equal(model.start_url, "/discover");
  assert.equal(model.display, "standalone");
  assert.match(model.description, /gated/i);

  const onDisk = JSON.parse(
    readFileSync(new URL("../public/manifest.webmanifest", import.meta.url), "utf8")
  );
  assert.equal(onDisk.start_url, model.start_url);
  assert.equal(onDisk.display, model.display);
});

test("list routes accept only nonnegative GraphQL integer page numbers", () => {
  const { driverPageIndex } = loadModule("lib/driver-page-index.ts");
  for (const invalid of [undefined, ["2", "3"], "-1", "1.5", "2147483648"]) {
    assert.equal(driverPageIndex(invalid), 0);
  }
  assert.equal(driverPageIndex("2"), 2);
});
