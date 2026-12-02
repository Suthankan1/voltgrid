import type { Page } from "@playwright/test";

function isHome(url: string, origin: string) {
  try {
    const parsed = new URL(url);
    return parsed.origin === origin && (parsed.pathname === "/" || parsed.pathname === "");
  } catch {
    return false;
  }
}

function isKeycloakAuth(url: string) {
  return url.includes("/protocol/openid-connect/auth");
}

/**
 * Complete the operator OIDC login against the local Keycloak fixture.
 *
 * On the Keycloak auth URL, wait for #username and submit credentials
 * (fill + #kc-login click), then wait for redirect to the app origin.
 * SSO may bounce home without a form — raced against form visibility.
 *
 * Apps spawned on free ports must use a redirect_uri registered in
 * integration-tests/oidc/voltgrid-test-realm.json (fixed ports or 127.0.0.1*).
 */
export async function signIn(page: Page, origin: string, username = "operator-a") {
  const password = process.env.VG_TEST_OIDC_PASSWORD;
  if (!password) throw new Error("Start the local OIDC fixture and export its test password");

  await page.goto(origin + "/api/auth/login", { waitUntil: "domcontentloaded" });

  await page.waitForURL(
    url => isHome(url.toString(), origin) || isKeycloakAuth(url.toString()),
    { timeout: 30_000 },
  );
  if (isHome(page.url(), origin)) return;

  const login = page.locator("#username");
  const formReady = login.waitFor({ state: "visible", timeout: 20_000 }).then(() => "form" as const);
  const ssoHome = page
    .waitForURL(url => isHome(url.toString(), origin), { timeout: 20_000 })
    .then(() => "home" as const);

  const winner = await Promise.race([formReady, ssoHome]).catch(() => null);
  if (winner === "home" || isHome(page.url(), origin)) return;

  if (winner !== "form") {
    throw new Error(
      `Keycloak auth URL has no #username — check redirect_uri allowlist (last url=${page.url()})`,
    );
  }

  await login.fill(username);
  await page.locator("#password").fill(password);
  await Promise.all([
    page.waitForURL(url => isHome(url.toString(), origin), { timeout: 30_000 }),
    page.locator("#kc-login").click(),
  ]);
}
