import assert from "node:assert/strict";
import { readFileSync } from "node:fs";
import { createRequire } from "node:module";
import path from "node:path";
import { test } from "node:test";
import vm from "node:vm";

const require = createRequire(import.meta.url);
const ts = require("typescript");
const libDir = path.resolve(new URL("../src/lib", import.meta.url).pathname);

function loadTs(relPath) {
  const absPath = path.resolve(libDir, relPath);
  const source = readFileSync(absPath, "utf8");
  const { outputText } = ts.transpileModule(source, {
    compilerOptions: {
      module: ts.ModuleKind.CommonJS,
      target: ts.ScriptTarget.ES2022,
      esModuleInterop: true,
    },
  });
  const mod = { exports: {} };
  vm.runInThisContext(`(function(exports, require, module) {\n${outputText}\n})`)(
    mod.exports,
    id => id.startsWith("./") ? loadTs(id + ".ts") : require(id),
    mod,
  );
  return mod.exports;
}

const chrome = loadTs("driver-auth-chrome.ts");

test("sign-in chrome is unavailable when OIDC is not configured", () => {
  const model = chrome.buildSignInChromeModel({
    oidcConfigured: false,
    authenticated: false,
  });
  assert.equal(model.availability, "unavailable");
  assert.equal(model.continueAllowed, false);
  assert.match(model.detail, /OIDC is not configured/i);
});

test("sign-in chrome is ready when OIDC is configured and anonymous", () => {
  const model = chrome.buildSignInChromeModel({
    oidcConfigured: true,
    authenticated: false,
  });
  assert.equal(model.availability, "ready");
  assert.equal(model.continueAllowed, true);
  assert.equal(model.returnPath, "/discover");
});

test("sign-in chrome shows signed-in state without enabling live actions", () => {
  const model = chrome.buildSignInChromeModel({
    oidcConfigured: true,
    authenticated: true,
    displayName: "Driver One",
    returnPath: "/history",
  });
  assert.equal(model.availability, "signed-in");
  assert.equal(model.continueAllowed, false);
  assert.equal(model.signedInAs, "Driver One");
  assert.equal(model.returnPath, "/history");
  assert.match(model.detail, /DISABLED/);
});

test("auth gate withholds auth-required routes when anonymous", () => {
  const model = chrome.buildAuthGateModel({
    requiresAuth: true,
    authenticated: false,
    routeLabel: "History",
  });
  assert.equal(model.requiresAuth, true);
  assert.equal(model.authenticated, false);
  assert.equal(model.title, "Sign in required");
  assert.equal(model.signInHref, "/sign-in");
});

test("auth gate is silent when authenticated", () => {
  const model = chrome.buildAuthGateModel({
    requiresAuth: true,
    authenticated: true,
    routeLabel: "History",
  });
  assert.equal(model.authenticated, true);
  assert.equal(model.detail, "");
});

test("login destinations round-trip only supported application pages", () => {
  const gate = chrome.buildAuthGateModel({ requiresAuth: true, authenticated: false, routeLabel: "History", returnPath: "/history" });
  assert.equal(new URL(gate.signInHref, "https://voltgrid.test").searchParams.get("returnTo"), "/history");
  assert.equal(chrome.driverReturnPath("/history"), "/history");
  assert.equal(chrome.driverReturnPath("/quote"), "/quote");
  for (const path of [
    "/unknown",
    "/api/auth/login",
    undefined,
    "//evil.example.test",
    "https://evil.example.test",
    "/\\evil",
    "/history/../admin",
    "%2F%2Fevil.example.test",
  ]) {
    assert.equal(chrome.driverReturnPath(path), "/discover");
  }
});
