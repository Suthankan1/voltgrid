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
      return loadModule(path.relative(srcDir, resolveTs(path.resolve(path.dirname(absPath), id))));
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

const policy = loadModule("lib/localization-policy.ts");
const chrome = loadModule("lib/localization-chrome.ts");

test("locale resolution never invents unsupported tags", () => {
  assert.equal(policy.resolveDriverLocale("si"), "si");
  assert.equal(policy.resolveDriverLocale("ta-LK"), "ta");
  assert.equal(policy.resolveDriverLocale("fr"), "en");
  assert.equal(policy.resolveDriverLocale(null, "si-LK,en;q=0.8"), "si");
});

test("native review claim stays false even when server echoes true", () => {
  assert.equal(
    policy.mayClaimNativeReview({
      translationReviewStatus: "APPROVED",
      nativeReviewClaimed: true,
      defaultLocale: "en",
      supportedLocales: ["en", "si", "ta"],
      catalogReadsAllowed: true,
    }),
    false,
  );
  const interpreted = policy.interpretLocalizationStatus({
    translationReviewStatus: "APPROVED",
    nativeReviewClaimed: true,
    defaultLocale: "en",
    supportedLocales: ["en", "si", "ta"],
    catalogReadsAllowed: true,
  });
  assert.equal(interpreted.reviewStatus, "UNVERIFIED_BY_NATIVE_REVIEW");
  assert.equal(interpreted.nativeReviewClaimed, false);
});

test("chrome model keeps native claim off for live catalogs", () => {
  const model = chrome.buildLocalizationChromeModel({
    state: "live",
    locale: "si",
    status: {
      translationReviewStatus: "UNVERIFIED_BY_NATIVE_REVIEW",
      nativeReviewClaimed: false,
      defaultLocale: "en",
      supportedLocales: ["en", "si", "ta"],
      catalogReadsAllowed: true,
    },
    messages: [{ key: "nav.discover", text: "සොයන්න", locale: "si" }],
    statusInterpretation: policy.interpretLocalizationStatus({
      translationReviewStatus: "UNVERIFIED_BY_NATIVE_REVIEW",
      nativeReviewClaimed: false,
      defaultLocale: "en",
      supportedLocales: ["en", "si", "ta"],
      catalogReadsAllowed: true,
    }),
    catalogInterpretation: policy.interpretLocalizationCatalog(
      [{ key: "nav.discover", text: "සොයන්න", locale: "si" }],
      "si",
    ),
  });
  assert.equal(model.availability, "live");
  assert.equal(model.nativeReviewClaimed, false);
  assert.equal(model.items.length, 1);
  assert.equal(model.activeLocale, "si");
});

test("unavailable snapshot withholds catalog invent", () => {
  const model = chrome.buildLocalizationChromeModel({
    state: "unavailable",
    locale: "en",
    message: "Station API is not configured.",
    statusInterpretation: policy.interpretLocalizationStatus(null),
    catalogInterpretation: policy.interpretLocalizationCatalog(null, "en"),
  });
  assert.equal(model.availability, "unavailable");
  assert.equal(model.items.length, 0);
  assert.match(model.message, /not configured/i);
});

test("browser language weights, ties and exclusions respect driver preferences", () => {
  assert.equal(policy.resolveDriverLocale(null, "si;q=0.3, ta-LK;q=0.8"), "ta");
  assert.equal(policy.resolveDriverLocale(null, "si;q=0, ta;q=bad, en"), "en");
  assert.equal(policy.resolveDriverLocale(null, "ta,si"), "ta");
  assert.equal(policy.resolveDriverLocale(["ta", "si"], "si"), "si");
});

test("only a readable catalog array can produce a live localization snapshot", async (t) => {
  const api = loadModule("lib/localization-api.ts");
  const previous = process.env.STATION_GRAPHQL_URL;
  process.env.STATION_GRAPHQL_URL = "http://localhost/graphql";
  t.after(() => {
    if (previous === undefined) delete process.env.STATION_GRAPHQL_URL;
    else process.env.STATION_GRAPHQL_URL = previous;
  });
  for (const [allowed, catalog, expected] of [
    [true, [], "live"], [true, null, "unavailable"], [false, [], "unavailable"],
    [true, [{ locale: "en", key: "key", text: " " }], "unavailable"],
  ]) {
    const fetch = t.mock.method(globalThis, "fetch", async () => Response.json({ data: {
      localizationStatus: { translationReviewStatus: "UNVERIFIED", nativeReviewClaimed: false,
        defaultLocale: "en", supportedLocales: ["en"], catalogReadsAllowed: allowed },
      localizationCatalog: catalog,
    } }));
    assert.equal((await api.getDriverLocalization({ organizationId: "org" })).state, expected);
    fetch.mock.restore();
  }
});
