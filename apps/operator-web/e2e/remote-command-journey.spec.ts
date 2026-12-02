import { createServer } from "node:http";
import { spawn } from "node:child_process";
import { test, expect } from "@playwright/test";
import { signIn } from "./sign-in";
import { respondToOrganizationAccess } from "./organization-fixture";

function getFreePort(): Promise<number> {
  return new Promise((resolve, reject) => {
    const server = createServer();
    server.listen(0, "127.0.0.1", () => {
      const addr = server.address();
      const port = typeof addr === "object" && addr ? addr.port : 0;
      server.close(err => (err ? reject(err) : resolve(port)));
    });
  });
}

/**
 * Residual OPS-01 operator journey over landed remote-command UI.
 * Fail-closed offline / unknown capability; gated start/stop when verified.
 * Does not claim live hardware or extended unlock/reset/firmware.
 *
 * App listens on allowlisted Keycloak redirect port 4314 (voltgrid-test-realm
 * redirectUris). Random getFreePort() ports are rejected by Keycloak and leave
 * signIn stuck on /openid-connect/auth with no #username form.
 * Empty storageState avoids the shared 4310 operator-auth.json leaking in.
 */
test.use({ storageState: { cookies: [], origins: [] } });

/** Registered in integration-tests/oidc/voltgrid-test-realm.json redirectUris. */
const REMOTE_COMMAND_APP_PORT = 4314;

test("remote operations journey: offline withhold, unknown capability, gated start/stop, extended DISABLED", async ({
  page,
  context,
}) => {
  test.setTimeout(120_000);

  type FixtureScenario = "offline" | "unknown-capability" | "gated-ready";
  let scenario: FixtureScenario = "offline";
  const recordedMutations: string[] = [];

  const stationOnline = {
    id: "CP-OPS",
    name: "Harbor Remote Ops",
    status: "ONLINE",
    organizationId: "org_fixture_a",
  };

  const capableConnectors = [
    {
      evseId: 1,
      connectorId: 1,
      status: "AVAILABLE",
      statusUpdatedAt: "2026-12-02T04:00:00Z",
      supportedCommandsJson: '["RequestStartTransaction","RequestStopTransaction"]',
      definitivelyAvailable: true,
      statusFreshness: "FRESH",
    },
    {
      evseId: 2,
      connectorId: 1,
      status: "OCCUPIED",
      statusUpdatedAt: "2026-12-02T04:01:00Z",
      supportedCommandsJson: '["RequestStopTransaction"]',
      definitivelyAvailable: false,
      statusFreshness: "FRESH",
    },
  ];

  const unknownConnectors = [
    {
      evseId: 1,
      connectorId: 1,
      status: "AVAILABLE",
      statusUpdatedAt: "2026-12-02T04:00:00Z",
    },
  ];

  const activeSession = {
    stationId: "CP-OPS",
    transactionId: "TX-OPS-1",
    evseId: 2,
    connectorId: 1,
    status: "ACTIVE",
    startedAt: "2026-12-02T03:30:00Z",
    endedAt: null,
    lastSequenceNumber: 4,
  };

  const apiServer = createServer((req, res) => {
    if (respondToOrganizationAccess(req, res)) return;
    if (req.url === "/health") {
      res.end("ok");
      return;
    }

    let body = "";
    req.on("data", chunk => {
      body += chunk;
    });
    req.on("end", () => {
      let query = "";
      let variables: Record<string, unknown> = {};
      try {
        const parsed = JSON.parse(body || "{}") as {
          query?: string;
          variables?: Record<string, unknown>;
        };
        query = parsed.query ?? "";
        variables = parsed.variables ?? {};
      } catch {
        res.writeHead(400).end("bad json");
        return;
      }

      res.setHeader("Content-Type", "application/json");

      if (query.includes("OperatorRequestStart") || query.includes("requestStartTransaction")) {
        recordedMutations.push("requestStartTransaction");
        const input = (variables.input ?? {}) as Record<string, unknown>;
        res.end(
          JSON.stringify({
            data: {
              requestStartTransaction: {
                id: "cmd-start-1",
                stationId: input.stationId ?? "CP-OPS",
                action: "RequestStartTransaction",
                status: "REQUESTED",
                idempotencyKey: input.idempotencyKey ?? "ops-ui-start",
                transactionId: null,
                evseId: input.evseId ?? 1,
                remoteStartId: null,
                requestedAt: "2026-12-02T04:05:00Z",
                expiresAt: "2026-12-02T04:10:00Z",
                respondedAt: null,
                observedAt: null,
              },
            },
          }),
        );
        return;
      }

      if (query.includes("OperatorRequestStop") || query.includes("requestStopTransaction")) {
        recordedMutations.push("requestStopTransaction");
        const input = (variables.input ?? {}) as Record<string, unknown>;
        res.end(
          JSON.stringify({
            data: {
              requestStopTransaction: {
                id: "cmd-stop-1",
                stationId: input.stationId ?? "CP-OPS",
                action: "RequestStopTransaction",
                status: "REQUESTED",
                idempotencyKey: input.idempotencyKey ?? "ops-ui-stop",
                transactionId: input.transactionId ?? "TX-OPS-1",
                evseId: 2,
                remoteStartId: null,
                requestedAt: "2026-12-02T04:06:00Z",
                expiresAt: "2026-12-02T04:11:00Z",
                respondedAt: null,
                observedAt: null,
              },
            },
          }),
        );
        return;
      }

      if (query.includes("OperatorStation(") || query.includes("OperatorStation($id")) {
        if (scenario === "offline") {
          res.end(
            JSON.stringify({
              data: {
                station: { ...stationOnline, status: "OFFLINE" },
                stationConnectors: capableConnectors,
                stationTransactions: [activeSession],
              },
            }),
          );
          return;
        }
        if (scenario === "unknown-capability") {
          res.end(
            JSON.stringify({
              data: {
                station: stationOnline,
                stationConnectors: unknownConnectors,
                stationTransactions: [],
              },
            }),
          );
          return;
        }
        res.end(
          JSON.stringify({
            data: {
              station: stationOnline,
              stationConnectors: capableConnectors,
              stationTransactions: [activeSession],
            },
          }),
        );
        return;
      }

      res.writeHead(400).end("Unexpected query");
    });
  });

  const apiPort = await getFreePort();
  const appPort = REMOTE_COMMAND_APP_PORT;
  await new Promise<void>(resolve => apiServer.listen(apiPort, "127.0.0.1", resolve));

  const nextProc = spawn(
    "node",
    ["node_modules/next/dist/bin/next", "start", "--hostname", "127.0.0.1", "--port", String(appPort)],
    {
      cwd: process.cwd(),
      env: {
        ...process.env,
        OPERATOR_WEB_ORIGIN: `http://127.0.0.1:${appPort}`,
        OIDC_LOCAL_HTTP: "true",
        OPERATOR_LOCAL_WRITES: "true",
        STATION_GRAPHQL_URL: `http://127.0.0.1:${apiPort}/graphql`,
        OPERATIONS_GRAPHQL_URL: `http://127.0.0.1:${apiPort}/graphql`,
      },
      stdio: "ignore",
    },
  );

  const origin = `http://127.0.0.1:${appPort}`;

  try {
    for (let i = 0; i < 80; i++) {
      try {
        const station = await fetch(`${origin}/stations/CP-OPS`);
        const login = await fetch(`${origin}/api/auth/login`, { redirect: "manual" });
        // Wait until pages serve and the OIDC login route redirects (3xx) before sign-in.
        if (station.status < 500 && login.status >= 300 && login.status < 400) break;
      } catch {
        // retry until Next + auth routes are ready
      }
      await new Promise(r => setTimeout(r, 250));
    }

    await signIn(page, origin);
    await context.grantPermissions(["clipboard-read", "clipboard-write"], { origin });
    await page.setViewportSize({ width: 1280, height: 800 });

    // 1. Offline station: remote commands withheld
    scenario = "offline";
    await page.goto(`${origin}/stations/CP-OPS?section=operations`);
    await expect(page.getByRole("heading", { name: "Remote operations" })).toBeVisible();
    await expect(page.getByText("Remote commands withheld")).toBeVisible();
    await expect(page.getByRole("button", { name: "Request remote start" })).toHaveCount(0);
    await expect(page.getByRole("heading", { name: "Extended remote commands unavailable" })).toBeVisible();

    // 2. Online without verified capability: start blocked
    scenario = "unknown-capability";
    await page.goto(`${origin}/stations/CP-OPS?section=operations`);
    await expect(page.getByRole("heading", { name: "No start-capable connectors" })).toBeVisible();
    await expect(
      page.getByText(/unknown or missing verified capability/i).first(),
    ).toBeVisible();
    await expect(page.getByRole("button", { name: "Request remote start" })).toHaveCount(0);

    // 3. Verified capability: start + stop forms enable; extended stays DISABLED
    scenario = "gated-ready";
    await page.goto(`${origin}/stations/CP-OPS?section=operations`);
    await expect(page.getByRole("button", { name: "Request remote start" })).toBeVisible();
    await expect(page.getByRole("button", { name: "Request remote stop" })).toBeVisible();
    // TX id lives in a <select> option — Playwright treats <option> as hidden; assert value.
    await expect(page.locator('select[name="transactionId"]')).toHaveValue("TX-OPS-1");
    await expect(page.getByRole("heading", { name: "Extended remote commands unavailable" })).toBeVisible();

    await page.getByPlaceholder("RFID / token value").fill("RFID-OPS-1");
    await page.getByRole("button", { name: "Request remote start" }).click();
    await expect.poll(() => recordedMutations.includes("requestStartTransaction")).toBe(true);
  } finally {
    nextProc.kill();
    apiServer.close();
  }
});
