import assert from "node:assert/strict";
import { createRequire, registerHooks } from "node:module";
import { test } from "node:test";

test("logout rejects cross-origin requests and accepts same-origin CSRF-safe posts", async t => {
  const previous = {
    DRIVER_WEB_ORIGIN: process.env.DRIVER_WEB_ORIGIN,
    OIDC_ISSUER: process.env.OIDC_ISSUER,
    OIDC_CLIENT_ID: process.env.OIDC_CLIENT_ID,
    OIDC_CLIENT_SECRET: process.env.OIDC_CLIENT_SECRET,
    OIDC_AUDIENCE: process.env.OIDC_AUDIENCE,
    OIDC_LOCAL_HTTP: process.env.OIDC_LOCAL_HTTP,
  };
  Object.assign(process.env, {
    DRIVER_WEB_ORIGIN: "https://driver.example.test",
    OIDC_ISSUER: "https://identity.example.test/realms/drivers",
    OIDC_CLIENT_ID: "fixture-driver",
    OIDC_CLIENT_SECRET: "fixture-client-value",
    OIDC_AUDIENCE: "voltgrid-api",
    OIDC_LOCAL_HTTP: "",
  });
  t.after(() => {
    for (const [name, value] of Object.entries(previous)) {
      if (value === undefined) delete process.env[name];
      else process.env[name] = value;
    }
  });

  const require = createRequire(import.meta.url);
  const nextServer = require.resolve("next/server");
  const { NextRequest } = require("next/server");
  const lib = new URL("../src/lib/", import.meta.url);
  const hooks = registerHooks({
    resolve(specifier, context, nextResolve) {
      if (specifier === "next/server") return nextResolve(nextServer, context);
      if (specifier.startsWith("@/lib/")) {
        return nextResolve(new URL(specifier.slice(6) + ".ts", lib).href, context);
      }
      if (context.parentURL?.startsWith(lib.href) && /^\.\/[^.]+$/.test(specifier)) {
        return nextResolve(specifier + ".ts", context);
      }
      return nextResolve(specifier, context);
    },
  });
  t.after(() => hooks.deregister());

  const { sameOrigin } = await import("../src/lib/auth.ts");
  assert.equal(sameOrigin(new Request("https://driver.example.test/api/auth/logout", {
    headers: { origin: "https://driver.example.test" },
  })), true);
  assert.equal(sameOrigin(new Request("https://driver.example.test/api/auth/logout", {
    headers: { origin: "https://evil.example.test" },
  })), false);
  assert.equal(sameOrigin(new Request("https://driver.example.test/api/auth/logout")), false);

  const { POST: logout } = await import("../src/app/api/auth/logout/route.ts");
  const denied = await logout(new NextRequest("https://driver.example.test/api/auth/logout", {
    method: "POST",
    headers: { origin: "https://evil.example.test" },
  }));
  assert.equal(denied.status, 403);
  assert.equal(denied.headers.get("cache-control"), "private, no-store");
  assert.equal(denied.headers.get("set-cookie"), null);

  const allowed = await logout(new NextRequest("https://driver.example.test/api/auth/logout", {
    method: "POST",
    headers: { origin: "https://driver.example.test" },
  }));
  assert.equal(allowed.status, 303);
  assert.equal(allowed.headers.get("location"), "https://driver.example.test/sign-in");
});
