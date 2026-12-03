import assert from "node:assert/strict";
import { randomBytes } from "node:crypto";
import { once } from "node:events";
import { readFile } from "node:fs/promises";
import { createRequire } from "node:module";

const require = createRequire(new URL("../../apps/driver-web/package.json", import.meta.url));
const { chromium, expect, devices } = require("@playwright/test");
const oidc = await import(require.resolve("openid-client"));
const web = process.env.DRIVER_WEB_ORIGIN;
const station = process.env.STATION_ORIGIN;
const operations = process.env.OPERATIONS_ORIGIN;
const organizationId = "org_fixture_a";
const stationId = "VG-FIXTURE-A-STATION";
const driverSubject = "65203c33-875b-499b-97d3-5851bc2eec61";
const password = process.env.VG_TEST_OIDC_PASSWORD;
const past = "driver-fixture-past";
const active = "driver-fixture-active";
const sessionPath = transaction => "/session?stationId=" + stationId + "&transactionId=" + transaction;
const callback = web + "/api/auth/callback";

assert.ok(password && web && station && operations && process.env.OIDC_CLIENT_SECRET, "Isolated driver fixture environment required");
for (const origin of [web, station, operations, process.env.OIDC_ISSUER]) {
  assert.equal(new URL(origin).hostname, "127.0.0.1", "Fixture can only target loopback");
}

const config = await oidc.discovery(
  new URL(process.env.OIDC_ISSUER), process.env.OIDC_CLIENT_ID, process.env.OIDC_CLIENT_SECRET, undefined,
  { execute: [oidc.allowInsecureRequests, oidc.enableNonRepudiationChecks] },
);
const browser = await chromium.launch();
let socket;

async function keycloakLogin(page, username) {
  await page.locator("#username").fill(username);
  await page.locator("#password").fill(password);
  await page.locator("#kc-login").click();
}

async function fixtureAccessToken() {
  const page = await browser.newPage();
  try {
    const verifier = oidc.randomPKCECodeVerifier();
    const state = oidc.randomState();
    const nonce = oidc.randomNonce();
    const login = oidc.buildAuthorizationUrl(config, {
      redirect_uri: callback, scope: "openid", state, nonce, code_challenge_method: "S256",
      code_challenge: await oidc.calculatePKCECodeChallenge(verifier),
    });
    await page.route(callback + "?**", route => route.fulfill({ status: 200, body: "Fixture callback" }));
    await page.goto(login.href);
    const redirect = page.waitForRequest(request => request.url().startsWith(callback + "?"));
    await keycloakLogin(page, "operator-a");
    const response = await oidc.authorizationCodeGrant(config, new URL((await redirect).url()), {
      pkceCodeVerifier: verifier, expectedState: state, expectedNonce: nonce, idTokenExpected: true,
    });
    return response.access_token;
  } finally {
    await page.close();
  }
}

async function graph(token, query, variables, origin = station) {
  const response = await fetch(origin + "/graphql", {
    method: "POST",
    headers: { "Content-Type": "application/json", Authorization: "Bearer " + token, "X-Tenant-Id": organizationId },
    signal: AbortSignal.timeout(10000),
    body: JSON.stringify({ query, variables }),
  });
  assert.equal(response.status, 200);
  const result = await response.json();
  assert.ok(!result.errors?.length, JSON.stringify(result.errors));
  return result.data;
}

async function mutate(token, name, inputType, input, fields) {
  const result = await graph(token, `mutation Setup($input: ${inputType}!) { ${name}(input: $input) { ${fields} } }`, { input });
  return result[name];
}

async function openDriverDestination(page, name) {
  const navigation = page.getByRole("navigation", { name: "More destinations" });
  if (!(await navigation.isVisible())) {
    await page.getByText("More destinations", { exact: true }).click();
  }
  await navigation.getByRole("link", { name, exact: true }).click();
}

async function signIn(page, username, path = "/vehicles") {
  await page.goto(web + path);
  await page.getByRole("link", { name: "Continue to sign in" }).click();
  await page.getByRole("button", { name: "Continue to sign in" }).click();
  await keycloakLogin(page, username);
  await expect(page).toHaveURL(web + path);
}

function receiveFrame(socket, action, matches) {
  return new Promise((resolve, reject) => {
    const timeout = setTimeout(() => {
      socket.removeEventListener("message", receive);
      reject(new Error("Timed out waiting for OCPP " + action));
    }, 15000);
    function receive(event) {
      const frame = JSON.parse(event.data);
      if (!matches(frame)) return;
      clearTimeout(timeout);
      socket.removeEventListener("message", receive);
      resolve(frame);
    }
    socket.addEventListener("message", receive);
  });
}

async function ocppCall(id, action, payload) {
  const result = receiveFrame(socket, action, frame => frame[1] === id);
  socket.send(JSON.stringify([2, id, action, payload]));
  assert.equal((await result)[0], 3, action);
}

try {
  const token = await fixtureAccessToken();
  const vehicle = await mutate(token, "createDriverVehicle", "CreateDriverVehicleInput", {
    organizationId, displayName: "Fixture CCS2 Driver EV", connectorStandard: "CCS2", powerType: "DC", makeDefault: true,
  }, "id");
  const quote = await mutate(token, "createTariffQuote", "CreateTariffQuoteInput", {
    organizationId, stationId, siteId: "site_fixture_a", evseId: 1, energyKwh: 2, durationMinutes: 15,
  }, "id");
  const receipt = await mutate(token, "issueSessionReceipt", "IssueSessionReceiptInput", {
    organizationId, stationId, transactionId: past, quoteId: quote.id, energyKwh: 2, durationMinutes: 15,
  }, "id receiptNumber");
  const reservation = await mutate(token, "requestReservation", "RequestReservationInput", {
    organizationId, stationId, evseId: 2, capabilityOk: true, idempotencyKey: "fixture-reservation",
    windowStart: new Date(Date.now() + 600_000).toISOString(), windowEnd: new Date(Date.now() + 1_200_000).toISOString(),
  }, "id");
  const entry = await mutate(token, "joinWaitlist", "JoinWaitlistInput", {
    organizationId, stationId, evseId: 1, historicalSessionSamples: 0,
  }, "id");
  const plan = await mutate(token, "planRoute", "PlanRouteInput", {
    organizationId, originLat: "6.90", originLon: "79.85", destLat: "6.95", destLon: "79.90",
    vehicleId: vehicle.id, connectorType: "CCS2", locationConsent: true, connectorCompatible: true, coverageAvailable: true,
  }, "id");
  const devicePassword = randomBytes(24).toString("hex");
  await mutate(token, "provisionStationCredential", "ProvisionCredentialInput", {
    stationId, password: devicePassword,
  }, "credentialId");
  await mutate(token, "issueAuthorizationToken", "IssueAuthorizationTokenInput", {
    organizationId, idToken: driverSubject,
  }, "tokenId");

  const desktop = await browser.newPage();
  await signIn(desktop, "operator-a");
  await expect(desktop.getByText("Fixture CCS2 Driver EV")).toBeVisible();
  await desktop.getByRole("link", { name: "Discover", exact: true }).first().click();
  await expect(desktop.getByText("Fixture A Charging Site")).toBeVisible();
  await expect(desktop.getByText("Compatibility with Fixture CCS2 Driver EV: COMPATIBLE", { exact: true }).first()).toBeVisible();
  await desktop.getByRole("link", { name: "Tariff estimate" }).first().click();
  await expect(desktop.getByLabel("Charger ID")).toHaveValue(stationId);
  await desktop.getByLabel("Estimated energy (kWh)").fill("2");
  const duration = desktop.getByLabel("Estimated duration (minutes)");
  await duration.fill("15");
  await duration.press("Tab");
  const calculate = desktop.getByRole("button", { name: "Calculate estimate" });
  await expect(calculate).toBeFocused();
  const releaseQuote = Promise.withResolvers();
  await desktop.route("**/quote?**", async route => {
    if (route.request().method() !== "POST") return route.continue();
    const response = await route.fetch();
    await releaseQuote.promise;
    await route.fulfill({ response });
  });
  try {
    await calculate.press("Enter");
    const pending = desktop.getByRole("button", { name: "Calculating…" });
    await expect(pending).toBeDisabled();
    await expect(desktop.getByRole("status").filter({ hasText: "Calculating tariff estimate." })).toBeVisible();
  } finally {
    releaseQuote.resolve();
  }
  const estimate = desktop.getByRole("heading", { name: "Estimated total LKR 80.00" });
  await expect(estimate).toBeVisible();
  const quoteStatus = desktop.getByRole("status").filter({ has: estimate });
  await expect(quoteStatus).toBeFocused();
  await desktop.getByLabel("Charger ID").fill("VG-FIXTURE-B-STATION");
  await desktop.getByLabel("Estimated energy (kWh)").fill("2");
  await duration.fill("15");
  await calculate.click();
  await expect(desktop.getByRole("status").filter({ hasText: /unavailable|could not be calculated/ })).toBeFocused();
  await expect(estimate).toHaveCount(0);
  console.log("PASS desktop sign-in, signed navigation, vehicle, discovery, compatibility, keyboard quote and focus");

  await desktop.goto(web + "/history");
  const pastRecord = desktop.getByRole("listitem").filter({ has: desktop.getByRole("link", { name: "View session " + past }) });
  await expect(pastRecord.getByText("Download session receipt " + receipt.receiptNumber, { exact: false })).toBeVisible();
  const downloaded = desktop.waitForEvent("download");
  await pastRecord.getByRole("button", { name: "Download JSON" }).click();
  const receiptDocument = JSON.parse(await readFile(await (await downloaded).path(), "utf8"));
  assert.equal(receiptDocument.paidInvoiceClaim, false);
  assert.equal(receiptDocument.paymentCaptureEnabled, false);
  assert.equal(receiptDocument.receipt.currency, "LKR");
  assert.equal(receiptDocument.receipt.receiptNumber, receipt.receiptNumber);
  await pastRecord.getByRole("link", { name: "View session " + past }).click();
  await expect(desktop.getByText(/Freshness STALE/i)).toBeVisible();
  await desktop.goto(web + sessionPath(active));
  await expect(desktop.getByRole("heading", { name: "Session not found" })).toBeVisible();
  console.log("PASS owned history, receipt download, history-to-session and stale measurements");

  const mobile = await browser.newPage(devices["Pixel 7"]);
  await signIn(mobile, "operator-a");
  assert.ok(await mobile.evaluate(() => document.documentElement.scrollWidth <= window.innerWidth));
  await openDriverDestination(mobile, "Reservations");
  await expect(mobile.getByText(reservation.id)).toBeVisible();
  await expect(mobile.getByText(/Payment capture: false/i)).toBeVisible();
  await openDriverDestination(mobile, "Waitlist");
  await mobile.getByLabel("Station ID").fill(stationId);
  await mobile.getByLabel("EVSE ID").fill("1");
  await mobile.getByRole("button", { name: "View my entry" }).click();
  await expect(mobile.getByText(entry.id, { exact: false })).toBeVisible();
  await openDriverDestination(mobile, "Route");
  await mobile.getByLabel("Route plan ID").fill(plan.id);
  await mobile.getByRole("button", { name: "View plan" }).click();
  await expect(mobile.getByRole("region", { name: "Route plan", exact: true })).toBeVisible();
  await expect(mobile.getByText(/Live provider: false/i)).toBeVisible();
  await mobile.goto(web + "/history");
  await mobile.getByRole("link", { name: "Get support" }).first().click();
  await expect(mobile.getByRole("heading", { name: "Complaint intake" })).toBeVisible();
  await mobile.getByLabel("Complaint language").selectOption("si");
  await mobile.getByLabel("Subject").fill("Fixture charger feedback");
  await mobile.getByLabel("Description").fill("Fixture complaint from charging history. Support reference " + receipt.receiptNumber);
  await mobile.getByLabel("Description").press("Tab");
  const submitComplaint = mobile.getByRole("button", { name: "Submit complaint" });
  await expect(submitComplaint).toBeFocused();
  await submitComplaint.press("Enter");
  const createdComplaint = mobile.getByRole("status").filter({ hasText: /Complaint VG-T-.* · Open/ });
  await expect(createdComplaint).toBeFocused();
  const complaintReference = (await createdComplaint.innerText()).match(/VG-T-[A-Z0-9-]+/)?.[0];
  assert.ok(complaintReference);

  const triage = await graph(token, `query DriverComplaintFixture {
    operationalTickets { referenceCode subject source status }
  }`, {}, operations);
  assert.ok(triage.operationalTickets.some(ticket =>
    ticket.referenceCode === complaintReference && ticket.subject === "Fixture charger feedback"
      && ticket.source === "CUSTOMER_COMPLAINT" && ticket.status === "OPEN"));

  await mobile.reload();
  await mobile.getByLabel("Complaint reference").fill(complaintReference);
  await mobile.getByRole("button", { name: "Check status" }).click();
  await expect(mobile.getByRole("status").filter({ hasText: "Complaint " + complaintReference + " · Open" })).toBeFocused();
  await mobile.context().setOffline(true);
  await assert.rejects(mobile.reload(), /ERR_INTERNET_DISCONNECTED/);
  await mobile.context().setOffline(false);
  await mobile.goto(web + "/history");
  await expect(mobile.getByRole("link", { name: "View session " + past })).toBeVisible();
  console.log("PASS mobile persisted reservations, waitlists and local route, complaint intake, staff queue, owned lookup and network recovery");

  socket = new WebSocket(station.replace("http:", "ws:") + "/ocpp/" + stationId, {
    protocols: ["ocpp2.0.1"], headers: { Authorization: "Basic " + Buffer.from(stationId + ":" + devicePassword).toString("base64") },
  });
  await once(socket, "open", { signal: AbortSignal.timeout(10000) });
  await ocppCall("fixture-heartbeat", "Heartbeat", {});
  await ocppCall("fixture-available", "StatusNotification", {
    timestamp: new Date().toISOString(), connectorStatus: "Available", evseId: 1, connectorId: 1,
  });
  await desktop.getByLabel("Station ID").fill(stationId);
  await desktop.getByLabel("EVSE ID (start)").fill("1");
  const start = receiveFrame(socket, "RequestStartTransaction", frame => frame[0] === 2 && frame[2] === "RequestStartTransaction");
  await desktop.getByRole("button", { name: "Evaluate start (sandbox path)" }).click();
  const [startFrame] = await Promise.all([
    start,
    expect(desktop.getByText(/Sandbox SIMULATOR dispatch accepted/)).toBeVisible(),
  ]);
  const [, startId, , startPayload] = startFrame;
  assert.ok(Number.isSafeInteger(startPayload.remoteStartId) && startPayload.remoteStartId > 0);
  assert.equal(startPayload.evseId, 1);
  socket.send(JSON.stringify([3, startId, { status: "Accepted", transactionId: active }]));
  const transactionInfo = { transactionId: active, remoteStartId: startPayload.remoteStartId };
  const evse = { id: 1, connectorId: 1 };
  const started = { eventType: "Started", timestamp: new Date().toISOString(), triggerReason: "RemoteStart",
    seqNo: 0, transactionInfo, evse };
  await ocppCall("fixture-started", "TransactionEvent", started);
  await ocppCall("fixture-started-repeat", "TransactionEvent", started);
  const sampledAt = new Date().toISOString();
  await ocppCall("fixture-meter", "TransactionEvent", {
    eventType: "Updated", timestamp: sampledAt, triggerReason: "MeterValuePeriodic", seqNo: 1, transactionInfo,
    meterValue: [{ timestamp: sampledAt, sampledValue: [
      { value: 1, measurand: "Energy.Active.Import.Register", unitOfMeasure: { unit: "kWh" } },
    ] }],
  });
  await desktop.reload();
  await expect(desktop.getByText(/Lifecycle ACTIVE/)).toBeVisible();
  await expect(desktop.getByText(/Freshness FRESH/i)).toBeVisible();

  await desktop.getByLabel("Station ID").fill(stationId);
  await desktop.getByLabel("Owned session transaction ID (stop)").fill(active);
  const stop = receiveFrame(socket, "RequestStopTransaction", frame => frame[0] === 2 && frame[2] === "RequestStopTransaction");
  await desktop.getByRole("button", { name: "Evaluate stop (sandbox path)" }).click();
  const [stopFrame] = await Promise.all([
    stop,
    expect(desktop.getByText(/Sandbox SIMULATOR dispatch accepted/)).toBeVisible(),
  ]);
  const [, stopId, , stopPayload] = stopFrame;
  assert.equal(stopPayload.transactionId, active);
  socket.send(JSON.stringify([3, stopId, { status: "Accepted" }]));
  await ocppCall("fixture-ended", "TransactionEvent", {
    eventType: "Ended", timestamp: new Date().toISOString(), triggerReason: "RemoteStop", seqNo: 2, transactionInfo, evse,
  });
  await desktop.goto(web + "/history");
  await desktop.getByRole("link", { name: "View session " + active }).click();
  await expect(desktop.getByText(/Lifecycle ENDED/)).toBeVisible();
  console.log("PASS browser start, linked session, fresh telemetry, stop, and owned history through one OCPP lifecycle");

  for (const username of ["driver-peer", "operator-b"]) {
    const page = await browser.newPage();
    await signIn(page, username, "/history");
    await expect(page.getByRole("heading", { name: "No sessions yet" })).toBeVisible();
    await expect(page.getByRole("link", { name: "View session " + past })).toHaveCount(0);
    await expect(page.getByRole("button", { name: "Download JSON" })).toHaveCount(0);
    await expect(page.getByRole("link", { name: "View session " + active })).toHaveCount(0);
    for (const transaction of [past, active]) {
      await page.goto(web + sessionPath(transaction));
      await expect(page.getByRole("heading", { name: "Session not found" })).toBeVisible();
    }
    await page.goto(web + "/support");
    await page.getByLabel("Complaint reference").fill(complaintReference);
    await page.getByRole("button", { name: "Check status" }).click();
    await expect(page.getByRole("status").filter({ hasText: "No complaint found for that reference." })).toBeVisible();
    await page.close();
    console.log("PASS private sessions, receipts and complaint status denied for " + username);
  }
  console.log("Authenticated Driver journey: 6 cases passed");
} finally {
  socket?.close();
  await browser.close();
}
