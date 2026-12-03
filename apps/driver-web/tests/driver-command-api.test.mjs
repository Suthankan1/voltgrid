import assert from "node:assert/strict";
import { afterEach, test } from "node:test";

import { driverRequestStartTransaction } from "../src/lib/driver-command-api.ts";

const endpoint = "https://station.example.test/graphql";
const input = { organizationId: "org-fixture", stationId: "cp-fixture", evseId: 1, idempotencyKey: "idem-fixture" };
const headers = { Authorization: "Bearer fixture-user", "X-Tenant-Id": input.organizationId };
const decision = {
  action: "RequestStartTransaction",
  disposition: "DENIED_LIVE_HARDWARE_DISABLED",
  dispatchMode: "DISABLED",
  dispatched: false,
  stationId: input.stationId,
  idempotencyKey: input.idempotencyKey,
};
const originalFetch = globalThis.fetch;

afterEach(() => {
  globalThis.fetch = originalFetch;
});

test("command requires a session for the selected tenant and bounds the outgoing request", async () => {
  let requests = 0;
  globalThis.fetch = async (url, options) => {
    requests++;
    assert.equal(url, endpoint);
    assert.equal(options.headers.get("authorization"), headers.Authorization);
    assert.equal(options.headers.get("x-tenant-id"), input.organizationId);
    assert.equal(options.redirect, "error");
    assert.equal(options.cache, "no-store");
    assert.ok(options.signal instanceof AbortSignal);
    return Response.json({ data: { driverRequestStartTransaction: decision } });
  };

  await assert.rejects(driverRequestStartTransaction(endpoint, input), /active session/);
  await assert.rejects(
    driverRequestStartTransaction(endpoint, input, { ...headers, "X-Tenant-Id": "other-tenant" }),
    /active session/,
  );
  assert.equal(requests, 0);
  assert.deepEqual(await driverRequestStartTransaction(endpoint, input, headers), decision);
  assert.equal(requests, 1);
});

test("command fails without retry on unauthorized, unavailable, timeout or invalid responses", async () => {
  for (const reply of [
    () => new Response(null, { status: 401 }),
    () => new Response(null, { status: 503 }),
    () => { throw new DOMException("internal timeout", "TimeoutError"); },
    () => Response.json({ errors: [{ message: "internal fixture message" }] }),
    () => Response.json({ data: { driverRequestStartTransaction: { ...decision, stationId: "other-station" } } }),
    () => Response.json({ data: { otherField: decision } }),
    () => new Response("invalid JSON"),
  ]) {
    let requests = 0;
    globalThis.fetch = async () => { requests++; return reply(); };
    await assert.rejects(
      driverRequestStartTransaction(endpoint, input, headers),
      { message: "Station command could not be confirmed." },
    );
    assert.equal(requests, 1);
  }
});
