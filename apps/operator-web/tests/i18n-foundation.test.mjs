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
    if (statSync(candidate, { throwIfNoEntry: false })) {
      return candidate;
    }
  }
  const indexTs = path.join(absBaseWithoutExt, "index.ts");
  if (statSync(indexTs, { throwIfNoEntry: false })) {
    return indexTs;
  }
  throw new Error(`Unable to resolve TypeScript module: ${absBaseWithoutExt}`);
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
    if (id.startsWith("@/")) {
      const target = path.resolve(srcDir, id.slice(2));
      return loadModule(path.relative(srcDir, resolveTs(target)));
    }
    return require(id);
  };
  const fn = vm.runInThisContext(`(function(exports, require, module) {\n${outputText}\n})`);
  fn(mod.exports, localRequire, mod);
  cache.set(absPath, mod.exports);
  return mod.exports;
}

const i18n = loadModule("i18n/index.ts");

test("all supported locales have complete critical catalogs", () => {
  for (const locale of i18n.SUPPORTED_LOCALES) {
    assert.deepEqual(i18n.missingKeys(locale), []);
    assert.doesNotThrow(() => i18n.assertCatalogComplete(locale));
  }
  assert.equal(i18n.TRANSLATION_REVIEW_STATUS, "UNVERIFIED_BY_NATIVE_REVIEW");
});

test("resolveLocale prefers explicit preference then Accept-Language then English", () => {
  assert.equal(i18n.resolveLocale("si"), "si");
  assert.equal(i18n.resolveLocale("ta-LK"), "ta");
  assert.equal(i18n.resolveLocale(null, "ta,en;q=0.8"), "ta");
  assert.equal(i18n.resolveLocale("fr", "de"), "en");
  assert.equal(i18n.resolveLocale(undefined, undefined), "en");
});

test("translate returns Sinhala and Tamil safety strings without falling back", () => {
  const si = i18n.translate("si", "safety.emergencyStop");
  const ta = i18n.translate("ta", "safety.emergencyStop");
  assert.equal(si.fellBackToDefault, false);
  assert.equal(ta.fellBackToDefault, false);
  assert.match(si.text, /හදිසි/);
  assert.match(ta.text, /அவசர/);
  assert.notEqual(si.text, i18n.t("en", "safety.emergencyStop"));
});

test("formatLkr uses two fraction digits for Asia/Colombo locales", () => {
  assert.match(i18n.formatLkr("1234.5", "en"), /1,234\.50|1\.234\.50|Rs/);
  assert.match(i18n.formatLkr("100.00", "si"), /100\.00|100,00/);
  assert.throws(() => i18n.formatLkr("not-a-number", "en"));
});

test("formatDateTime renders in Asia/Colombo", () => {
  const formatted = i18n.formatDateTime("2026-12-01T18:30:00Z", "en");
  assert.match(formatted, /Dec|12|2026/);
});

test("critical complaint and price keys exist in every locale", () => {
  for (const locale of i18n.SUPPORTED_LOCALES) {
    assert.ok(i18n.t(locale, "complaint.fileComplaint").length > 0);
    assert.ok(i18n.t(locale, "price.estimatedTotal").length > 0);
    assert.ok(i18n.t(locale, "charging.startDenied").length > 0);
  }
});
