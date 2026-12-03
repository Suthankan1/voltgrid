import assert from "node:assert/strict";
import { execFileSync, fork } from "node:child_process";
import { createHash, randomBytes } from "node:crypto";
import { once } from "node:events";
import { mkdtempSync, readFileSync, rmSync, writeFileSync } from "node:fs";
import { createServer } from "node:http";
import { createRequire } from "node:module";
import { tmpdir } from "node:os";
import { join } from "node:path";
import { after, before, test } from "node:test";
import { setTimeout as delay } from "node:timers/promises";
import { fileURLToPath } from "node:url";

const root = new URL("../../", import.meta.url);
const requireOperator = createRequire(new URL("apps/operator-web/package.json", root));
const { chromium } = requireOperator("@playwright/test");
const { createRemoteJWKSet, jwtVerify } = await import(requireOperator.resolve("jose"));
const workerScript = fileURLToPath(new URL("./runtime-worker.mjs", import.meta.url));
const password = randomBytes(24).toString("hex");
const clientSecret = randomBytes(24).toString("hex");
const pgSecret = randomBytes(24).toString("hex");
const originalKey = randomBytes(32).toString("base64url");
const nextKey = randomBytes(32).toString("base64url");
const passwordPlaceholder = "${VG_TEST_OIDC_PASSWORD}";
const secretPlaceholder = "${VG_TEST_OIDC_CLIENT_SECRET}";
const origins = { operator: "", driver: "" };
const callbackServers = [];
const mode = { role: "SUPPORT" };
const processes = new Set();
const containers = [];
let fixtureDir, postgres, databasePort, issuer, browser, backend, backendUrl;

function docker(args, input) {
  try {
    return execFileSync("docker", args, { encoding: "utf8", input, timeout: 90_000, stdio: ["pipe", "pipe", "pipe"] }).trim();
  } catch (error) {
    const detail = [password, clientSecret, pgSecret, originalKey, nextKey].reduce(
      (message, secret) => message.replaceAll(secret, "[redacted]"),
      String(error.stderr ?? "").trim(),
    );
    throw new Error(`Docker fixture command ${args[0]} failed${detail ? ": " + detail : ""}`);
  }
}

function launch(args) {
  const id = docker(["run", "--detach", ...args]);
  containers.push(id);
  return id;
}

function port(id, inside) {
  return Number(docker(["port", id, String(inside)]).split(":").at(-1));
}

function sql(app, input) {
  return docker(["exec", "-i", postgres, "psql", "-XqAt", "-U", "postgres", "-v", "ON_ERROR_STOP=1",
    "-d", app === "postgres" ? "postgres" : `bff_${app}`], input);
}

async function eventually(check, timeout = 12_000) {
  const deadline = Date.now() + timeout;
  let last;
  while (Date.now() < deadline) {
    try {
      if (await check()) return;
    } catch (error) {
      last = error;
    }
    await delay(100);
  }
  throw new Error("Runtime fixture did not reach the expected state", { cause: last });
}

before(async () => {
  fixtureDir = mkdtempSync(join(tmpdir(), "voltgrid-bff-"));
  for (const app of Object.keys(origins)) {
    const server = createServer((_, response) => {
      response.writeHead(200, { "content-type": "text/plain", "cache-control": "no-store" });
      response.end("OIDC callback captured");
    }).listen(0, "127.0.0.1");
    callbackServers.push(server);
    await once(server, "listening");
    origins[app] = `http://127.0.0.1:${server.address().port}`;
  }
  const fixture = JSON.parse(readFileSync(new URL("integration-tests/oidc/voltgrid-test-realm.json", root), "utf8")
    .replaceAll(passwordPlaceholder, password).replaceAll(secretPlaceholder, clientSecret));
  fixture.accessTokenLifespan = 25;
  fixture.revokeRefreshToken = true;
  fixture.refreshTokenMaxReuse = 0;
  const template = fixture.clients[0];
  fixture.clients = Object.entries(origins).map(([app, origin]) => ({
    ...template, clientId: `voltgrid-${app}-web`, redirectUris: [origin + "/api/auth/callback"],
  }));
  const realm = join(fixtureDir, "voltgrid-test-realm.json");
  writeFileSync(realm, JSON.stringify(fixture));
  const keycloak = launch(["-p", "127.0.0.1::8080",
    "-v", `${realm}:/opt/keycloak/data/import/voltgrid-test-realm.json:ro`,
    "quay.io/keycloak/keycloak:26.8.2", "start-dev", "--import-realm"]);
  issuer = `http://127.0.0.1:${port(keycloak, 8080)}/realms/voltgrid-test`;

  // Use a fixed mapped port for the lifetime of this fixture, including the
  // stop/start test. A Docker-assigned port can be replaced on restart.
  const reserve = createServer().listen(0, "127.0.0.1");
  await once(reserve, "listening");
  databasePort = reserve.address().port;
  await new Promise(resolve => reserve.close(resolve));
  postgres = launch(["-p", `127.0.0.1:${databasePort}:5432`, "-e", `POSTGRES_PASSWORD=${pgSecret}`, "postgres:18.6"]);
  await eventually(() => docker(["exec", postgres, "pg_isready", "-h", "127.0.0.1"]).includes("accepting"), 35_000);
  const schema = ["001-session-store.sql", "002-login-transactions.sql"]
    .map(name => readFileSync(new URL(`infrastructure/postgresql/browser-sessions/${name}`, root), "utf8")).join("\n");
  for (const app of Object.keys(origins)) {
    sql("postgres", `
      CREATE ROLE ${app}_migrator NOLOGIN;
      CREATE ROLE ${app}_runtime LOGIN PASSWORD '${pgSecret}';
      CREATE DATABASE bff_${app};
      REVOKE ALL ON DATABASE bff_${app} FROM PUBLIC;
      GRANT CONNECT ON DATABASE bff_${app} TO ${app}_runtime;
      GRANT CREATE ON DATABASE bff_${app} TO ${app}_migrator;
    `);
    sql(app, `
      SET ROLE ${app}_migrator;
      ${schema}
      GRANT USAGE ON SCHEMA voltgrid_bff TO ${app}_runtime;
      GRANT EXECUTE ON ALL FUNCTIONS IN SCHEMA voltgrid_bff TO ${app}_runtime;
    `);
  }
  await eventually(async () => (await fetch(issuer + "/.well-known/openid-configuration")).ok, 60_000);
  const jwks = createRemoteJWKSet(new URL(issuer + "/protocol/openid-connect/certs"));
  backend = createServer(async (request, response) => {
    try {
      const { payload } = await jwtVerify(request.headers.authorization?.split(" ")[1] ?? "", jwks,
        { issuer, audience: "voltgrid-api", algorithms: ["RS256"] });
      const path = new URL(request.url, "http://127.0.0.1");
      const org = path.searchParams.get("organizationId");
      const allowed = path.pathname === "/api/operator/organization-access" && mode.role
        && (org === payload.org_id || org === "org_fixture_b");
      if (request.method === "POST" && mode.holdSwitch) await mode.holdSwitch();
      response.writeHead(allowed ? 200 : 403, { "content-type": "application/json" });
      response.end(JSON.stringify(allowed ? { organizationId: org, role: mode.role } : {}));
    } catch {
      response.writeHead(401).end();
    }
  }).listen(0, "127.0.0.1");
  await once(backend, "listening");
  backendUrl = `http://127.0.0.1:${backend.address().port}/graphql`;
  browser = await chromium.launch();
});

after(async () => {
  await browser?.close();
  backend?.closeAllConnections();
  backend?.close();
  for (const server of callbackServers) {
    server.closeAllConnections();
    server.close();
  }
  for (const child of processes) child.kill();
  for (const id of containers.reverse()) docker(["rm", "--force", id]);
  if (fixtureDir) rmSync(fixtureDir, { recursive: true, force: true });
});

async function replica(app, activeKey = "original", options = {}) {
  const prefix = `VOLTGRID_${app.toUpperCase()}_SESSION_`;
  const dbUrl = `postgresql://${app}_runtime:${pgSecret}@127.0.0.1:${databasePort}/bff_${app}`;
  const env = {
    PATH: process.env.PATH,
    NODE_ENV: "production", OIDC_LOCAL_HTTP: "true",
    OIDC_ISSUER: issuer, OIDC_CLIENT_ID: `voltgrid-${app}-web`,
    OIDC_CLIENT_SECRET: clientSecret, OIDC_AUDIENCE: "voltgrid-api",
    [`${app.toUpperCase()}_WEB_ORIGIN`]: origins[app],
    STATION_GRAPHQL_URL: backendUrl,
    [`${prefix}DATABASE_URL`]: dbUrl,
    [`${prefix}KEYS`]: JSON.stringify({ original: originalKey, renewed: nextKey }),
    [`${prefix}ACTIVE_KEY`]: activeKey,
    ...options,
  };
  const child = fork(workerScript, [app, origins[app]], { env });
  processes.add(child);
  child.once("exit", () => processes.delete(child));
  let nextRequest = 0;
  const entries = new Map();
  const events = new Map();
  const waiters = new Map();
  const exit = new Promise((_, reject) => {
    child.once("exit", () => reject(new Error("Browser-session replica exited")));
    child.once("error", reject);
  });
  exit.catch(() => undefined);
  child.on("message", message => {
    if (message.event) {
      const receive = waiters.get(message.event);
      if (receive) receive(message);
      else events.set(message.event, message);
      return;
    }
    const entry = entries.get(message.request);
    if (!entry) return;
    entries.delete(message.request);
    if ("error" in message) entry.reject(new Error(message.error));
    else entry.resolve(message.result);
  });

  function event(name) {
    if (events.has(name)) {
      const message = events.get(name);
      events.delete(name);
      return Promise.resolve(message);
    }
    return Promise.race([exit, new Promise(resolve => waiters.set(name, resolve))]);
  }

  function call(action, payload = {}) {
    const request = ++nextRequest;
    return Promise.race([exit, new Promise((resolve, reject) => {
      entries.set(request, { resolve, reject });
      child.send({ action, request, ...payload });
    })]);
  }
  await event("ready");
  return { call, event, stop: () => child.kill() };
}

function hash(handle) {
  return createHash("sha256").update(handle).digest("hex");
}

async function beginLogin(app, source) {
  const transaction = await source.call("login");
  assert.equal(transaction.status, 307);
  assert.match(transaction.login, /^[A-Za-z0-9_-]{43}$/);
  const page = await browser.newPage();
  try {
    const origin = origins[app];
    await page.goto(transaction.location);
    await page.locator("#username").fill("operator-a");
    await page.locator("#password").fill(password);
    await Promise.all([
      page.waitForURL(url => url.origin === origin && url.pathname === "/api/auth/callback"),
      page.locator("#kc-login").click(),
    ]);
    return { id: transaction.login, url: page.url() };
  } catch {
    throw new Error("The isolated browser did not complete the Keycloak authorization flow");
  } finally {
    await page.close();
  }
}

async function authenticate(app, first, second) {
  const callback = await beginLogin(app, first);
  const results = await Promise.all([first.call("callback", callback), second.call("callback", callback)]);
  assert.deepEqual(results.map(row => row.status).sort(), [307, 401]);
  const success = results.find(row => row.session);
  assert.match(success?.session, /^[A-Za-z0-9_-]{43}$/);
  return success.session;
}

async function withinRefreshWindow(replica, handle) {
  const session = await replica.call("inspect", { id: handle });
  assert.ok(session?.refresh);
  await delay(Math.max(1, session.tokenExpiresAt - Date.now() - 13_000));
  return session;
}

for (const app of Object.keys(origins)) {
  test(`${app}: signed-in peers rotate once, logout wins and revoked sessions survive restart`, { timeout: 95_000 }, async () => {
    mode.role = "SUPPORT";
    const primary = await replica(app);
    const peer = await replica(app, "renewed");
    const id = await authenticate(app, primary, peer);
    const before = await withinRefreshWindow(primary, id);
    await primary.call("watchRefresh", { hold: true });
    await peer.call("watchRefresh");
    const first = primary.call("active", { id });
    assert.equal((await primary.event("provider-rotated")).succeeded, true);
    const second = peer.call("active", { id });
    await primary.call("releaseRefresh");
    const results = await Promise.all([first, second]);
    assert.ok(results.every(result => result.active && result.token === results[0].token));
    assert.equal(await primary.call("countRefresh") + await peer.call("countRefresh"), 1);
    const after = await peer.call("inspect", { id });
    assert.notEqual(after.refresh, before.refresh);
    assert.equal(sql(app, `SELECT revision FROM voltgrid_bff.session_envelope WHERE handle_hash=decode('${hash(id)}','hex');`), "2");

    mode.role = "VIEWER";
    assert.deepEqual((await peer.call("active", { id })).roles, ["VIEWER"]);
    if (app === "operator") {
      assert.equal((await peer.call("switch", { id, organizationId: "org_fixture_b" })).status, 200);
      assert.equal((await primary.call("active", { id })).organizationId, "org_fixture_b");
      assert.equal(sql(app, `SELECT key_id FROM voltgrid_bff.session_envelope WHERE handle_hash=decode('${hash(id)}','hex');`), "renewed");
    }

    await withinRefreshWindow(peer, id);
    await peer.call("watchRefresh", { hold: true });
    const rotating = peer.call("active", { id });
    const replaced = await peer.event("provider-rotated");
    assert.equal(replaced.succeeded, true);
    assert.ok(replaced.refresh);
    const loggingOut = primary.call("logout", { id });
    await eventually(() => sql(app, `SELECT count(*) FROM voltgrid_bff.session_grant WHERE handle_hash=decode('${hash(id)}','hex');`) === "0");
    assert.equal((await primary.call("active", { id })).active, false);
    await peer.call("releaseRefresh");
    assert.equal((await rotating).active, false);
    assert.equal((await loggingOut).status, 303);
    assert.deepEqual(await primary.call("revocation"), { refresh: replaced.refresh, succeeded: true });
    assert.equal(sql(app, `SELECT count(*) FROM voltgrid_bff.session_envelope WHERE handle_hash=decode('${hash(id)}','hex');`), "0");
    primary.stop();
    const restarted = await replica(app, "renewed");
    assert.equal((await restarted.call("active", { id })).active, false);
  });

  test(`${app}: expired, tampered, missing-key and inaccessible sessions fail closed`, { timeout: 75_000 }, async () => {
    mode.role = "SUPPORT";
    const primary = await replica(app);
    const peer = await replica(app, "renewed");
    const id = await authenticate(app, primary, peer);
    const handle = hash(id);
    assert.equal(sql(app, `SELECT has_table_privilege('${app}_runtime','voltgrid_bff.session_envelope','SELECT');`), "f");
    assert.equal(sql(app, `SELECT has_table_privilege('${app}_runtime','voltgrid_bff.login_transaction','SELECT');`), "f");
    const invalid = await replica(app, "renewed", {
      [`VOLTGRID_${app.toUpperCase()}_SESSION_KEYS`]: JSON.stringify({ renewed: nextKey }),
    });
    assert.equal((await invalid.call("active", { id })).active, false);
    assert.equal((await peer.call("active", { id })).active, true);
    const ciphertext = sql(app, `SELECT encode(ciphertext,'hex') FROM voltgrid_bff.session_envelope WHERE handle_hash=decode('${handle}','hex');`);
    assert.match(ciphertext, /^[0-9a-f]+$/);
    sql(app, `UPDATE voltgrid_bff.session_envelope SET ciphertext=set_byte(ciphertext, 0, get_byte(ciphertext, 0) # 1) WHERE handle_hash=decode('${handle}','hex');`);
    assert.equal((await peer.call("active", { id })).active, false);
    sql(app, `UPDATE voltgrid_bff.session_envelope SET ciphertext=decode('${ciphertext}','hex'), expires_at=clock_timestamp() - interval '1 second' WHERE handle_hash=decode('${handle}','hex');`);
    assert.equal((await peer.call("active", { id })).active, false);

    const live = await authenticate(app, primary, peer);
    mode.role = null;
    assert.equal((await primary.call("active", { id: live })).active, false);
    mode.role = "SUPPORT";
    assert.equal((await peer.call("active", { id: live })).active, false);
    const outage = await replica(app, "renewed", {
      [`VOLTGRID_${app.toUpperCase()}_SESSION_DATABASE_URL`]: `postgresql://${app}_runtime:${pgSecret}@127.0.0.1:1/bff_${app}`,
    });
    const valid = await authenticate(app, primary, peer);
    assert.equal((await outage.call("active", { id: valid })).active, false);
    assert.equal((await outage.call("login")).status, 503);
    const badConfig = await replica(app, "missing");
    assert.equal((await badConfig.call("login")).status, 503);
    assert.equal((await badConfig.call("active", { id: valid })).active, false);
    assert.equal((await primary.call("active", { id: valid })).active, true);

    sql(app, `INSERT INTO voltgrid_bff.login_transaction SELECT
      sha256(convert_to(i::text,'UTF8')), clock_timestamp() + interval '1 minute', 'fixture', decode(repeat('ab',32),'hex')
      FROM generate_series(1,1000) i;`);
    assert.equal((await primary.call("login")).status, 503);
    assert.equal(sql(app, "SELECT count(*) FROM voltgrid_bff.login_transaction;"), "1000");
    sql(app, "DELETE FROM voltgrid_bff.login_transaction WHERE key_id='fixture';");

    sql(app, `INSERT INTO voltgrid_bff.session_envelope(handle_hash, expires_at, key_id, ciphertext)
      SELECT sha256(convert_to('capacity-' || i::text,'UTF8')), clock_timestamp() + interval '1 minute',
        'fixture', decode(repeat('ab',32),'hex')
      FROM generate_series(1, (SELECT 10000 - count(*) FROM voltgrid_bff.session_envelope)) i;`);
    const blocked = await beginLogin(app, primary);
    assert.equal((await peer.call("callback", blocked)).status, 401);
    assert.equal(sql(app, "SELECT count(*) FROM voltgrid_bff.session_envelope;"), "10000");
    sql(app, "DELETE FROM voltgrid_bff.session_envelope WHERE key_id='fixture';");
  });
}

test("operator: logout racing a locked organization update prevents persisted access", { timeout: 60_000 }, async () => {
  mode.role = "SUPPORT";
  const primary = await replica("operator");
  const peer = await replica("operator");
  const id = await authenticate("operator", primary, peer);
  let release;
  let acquired;
  const insideSwitch = new Promise(resolve => { acquired = resolve; });
  mode.holdSwitch = () => new Promise(resolve => {
    release = resolve;
    acquired();
  });
  try {
    const switching = primary.call("switch", { id, organizationId: "org_fixture_b" });
    await insideSwitch;
    const logout = peer.call("logout", { id });
    await eventually(() => sql("operator", `SELECT count(*) FROM voltgrid_bff.session_grant
      WHERE handle_hash=decode('${hash(id)}','hex');`) === "0");
    assert.equal((await peer.call("active", { id })).active, false);
    release();
    assert.equal((await switching).status, 401);
    assert.equal((await logout).status, 303);
    assert.equal((await primary.call("active", { id })).active, false);
  } finally {
    release?.();
    mode.holdSwitch = undefined;
  }
});

test("both applications fail closed during an actual database outage", { timeout: 80_000 }, async () => {
  mode.role = "SUPPORT";
  const live = [];
  for (const app of Object.keys(origins)) {
    const first = await replica(app);
    const other = await replica(app);
    const id = await authenticate(app, first, other);
    live.push({ first, other, id });
  }
  docker(["stop", "-t", "2", postgres]);
  try {
    for (const { first, other, id } of live) {
      assert.equal((await first.call("active", { id })).active, false);
      assert.equal((await other.call("login")).status, 503);
      assert.equal((await first.call("logout", { id })).status, 503);
    }
  } finally {
    docker(["start", postgres]);
    await eventually(() => docker(["exec", postgres, "pg_isready", "-h", "127.0.0.1"]).includes("accepting"));
  }
  for (const { first, other, id } of live) {
    await eventually(async () => (await first.call("active", { id })).active);
    assert.equal((await other.call("logout", { id })).status, 303);
    assert.equal((await first.call("active", { id })).active, false);
  }
});
