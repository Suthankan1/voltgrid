import { createHash } from "node:crypto";
import { createRequire, registerHooks } from "node:module";
import { pathToFileURL } from "node:url";

const [, , app, origin] = process.argv;
const appRoot = new URL(`../../apps/${app}-web/`, import.meta.url);
const requireFromApp = createRequire(new URL("package.json", appRoot));
const { NextRequest } = requireFromApp("next/server");
const lib = new URL("src/lib/", appRoot);
const nextServer = pathToFileURL(requireFromApp.resolve("next/server")).href;

registerHooks({
  resolve(specifier, context, nextResolve) {
    if (specifier === "next/server") {
      return nextResolve(nextServer, context);
    }
    if (specifier.startsWith("@/lib/")) {
      return nextResolve(new URL(specifier.slice(6) + ".ts", lib).href, context);
    }
    if (context.parentURL?.startsWith(lib.href) && /^\.\/[^.]+$/.test(specifier)) {
      return nextResolve(specifier + ".ts", context);
    }
    return nextResolve(specifier, context);
  },
});

const auth = await import(new URL("auth.ts", lib));
const { getProvider, oidc } = await import(new URL("oidc.ts", lib));
const login = await import(new URL("src/app/api/auth/login/route.ts", appRoot));
const callback = await import(new URL("src/app/api/auth/callback/route.ts", appRoot));
const logout = await import(new URL("src/app/api/auth/logout/route.ts", appRoot));
const switchOrg = app === "operator" ? await import(new URL("src/app/api/auth/switch-org/route.ts", appRoot)) : null;
let releaseRefresh;
let refreshRequests = 0;
let lastRevocation;

function browserRequest(url, { cookie, method = "GET", json } = {}) {
  const headers = { origin };
  if (cookie) headers.cookie = cookie;
  if (json) headers["content-type"] = "application/json";
  return new NextRequest(url, { method, headers, ...(json ? { body: JSON.stringify(json) } : {}) });
}

function summarizeResponse(response) {
  return {
    status: response.status,
    location: response.headers.get("location"),
    login: response.cookies.get(auth.LOGIN_COOKIE_NAME)?.value,
    session: response.cookies.get(auth.SESSION_COOKIE_NAME)?.value,
  };
}

function fingerprint(value) {
  return value ? createHash("sha256").update(value).digest("hex") : null;
}

async function perform(message) {
  const cookie = message.id && `${auth.SESSION_COOKIE_NAME}=${message.id}`;
  switch (message.action) {
    case "login":
      return summarizeResponse(await login.GET(browserRequest(origin + "/api/auth/login")));
    case "callback":
      return summarizeResponse(await callback.GET(browserRequest(message.url, {
        cookie: `${auth.LOGIN_COOKIE_NAME}=${message.id}`,
      })));
    case "logout":
      return summarizeResponse(await logout.POST(browserRequest(origin + "/api/auth/logout", { method: "POST", cookie })));
    case "switch":
      return summarizeResponse(await switchOrg.POST(browserRequest(origin + "/api/auth/switch-org", {
        method: "POST", cookie, json: { organizationId: message.organizationId },
      })));
    case "active": {
      const result = await auth.resolveActiveSession(message.id);
      return { active: result.isAuthenticated, token: fingerprint(result.token), roles: result.user?.roles,
        organizationId: result.user?.activeOrganizationId };
    }
    case "inspect": {
      const result = await auth.getBrowserSessionRecord(message.id);
      if (!result) return null;
      return { tokenExpiresAt: result.tokenExpiresAt, refresh: fingerprint(result.refreshToken) };
    }
    case "revocation":
      return lastRevocation ?? null;
    case "countRefresh":
      return refreshRequests;
    case "watchRefresh": {
      const { client } = await getProvider();
      let hold = message.hold;
      client[oidc.customFetch] = async (url, options) => {
        const parameters = new URLSearchParams(String(options?.body));
        const refresh = parameters.get("grant_type") === "refresh_token";
        if (refresh) refreshRequests++;
        const result = await fetch(url, options);
        if (new URL(url).pathname.endsWith("/revoke")) {
          lastRevocation = { refresh: fingerprint(parameters.get("token")), succeeded: result.ok };
        }
        if (refresh && hold) {
          hold = false;
          const tokens = await result.clone().json();
          await new Promise(done => {
            releaseRefresh = done;
            process.send({ event: "provider-rotated", succeeded: result.ok, refresh: fingerprint(tokens.refresh_token) });
          });
        }
        return result;
      };
      return true;
    }
    case "releaseRefresh":
      releaseRefresh?.();
      return true;
    default:
      throw new Error("Unknown browser-session fixture operation");
  }
}

process.on("message", async message => {
  try {
    process.send({ request: message.request, result: await perform(message) });
  } catch (error) {
    process.send({ request: message.request, error: error.message });
  }
});
process.send({ event: "ready" });
