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
  const localRequire = id => {
    if (id.startsWith("./") || id.startsWith("../")) {
      return loadModule(path.relative(srcDir, resolveTs(path.resolve(path.dirname(absPath), id))));
    }
    return require(id);
  };
  vm.runInThisContext(`(function(exports, require, module) {\n${outputText}\n})`)(mod.exports, localRequire, mod);
  cache.set(absPath, mod.exports);
  return mod.exports;
}

const policy = loadModule("lib/host-portal-policy.ts");

test("host finance and uptime claims stay disabled in pilot", () => {
  assert.equal(policy.HOST_FINANCE_VIEW_MODE, "DISABLED");
  assert.equal(policy.HOST_PORTAL_PILOT_MODE, "READ_ONLY_OPERATIONS");
  assert.equal(policy.mayShowHostFinanceViews(), false);
  assert.equal(policy.mayClaimHostUptimePercent(), false);
  assert.equal(policy.mayExportHostOperationalReport(), true);
});

test("host only sees explicitly assigned active sites", () => {
  const assignments = [
    { organizationId: "org-a", siteId: "site-1", userId: "host-1", status: "ACTIVE" },
    { organizationId: "org-a", siteId: "site-2", userId: "host-1", status: "REVOKED" },
    { organizationId: "org-a", siteId: "site-3", userId: "host-2", status: "ACTIVE" },
    { organizationId: "org-b", siteId: "site-1", userId: "host-1", status: "ACTIVE" },
  ];
  assert.deepEqual(
    policy.filterSitesForHost(assignments, "org-a", "host-1", ["site-1", "site-2", "site-3", "site-9"]),
    ["site-1"],
  );
});

test("gate interpretation refuses finance and uptime enablement echoes", () => {
  const interpreted = policy.interpretHostPortalStatus({
    pilotMode: "READ_ONLY_OPERATIONS",
    financeViewMode: "ENABLED",
    uptimeClaimAllowed: true,
    financeViewsEnabled: true,
  });
  assert.equal(interpreted.financeViewMode, "DISABLED");
  assert.equal(interpreted.financeViewsEnabled, false);
  assert.equal(interpreted.uptimeClaimAllowed, false);
  assert.match(interpreted.detail, /DISABLED|withheld/i);
});
