import assert from "node:assert/strict";
import { registerHooks } from "node:module";
import { afterEach, beforeEach, test } from "node:test";

const auth = registerHooks({
  resolve(id, context, nextResolve) {
    if (id === "./auth") {
      return {
        url: "data:text/javascript,export const getAuthHeaders=async()=>({}),getMutationAuthHeaders=getAuthHeaders",
        shortCircuit: true,
      };
    }
    return nextResolve(id, context);
  },
});
const { getOrganizations, getSites, getOrganizationMembers, getAdministrativeAuditEvents, getAuthorizationTokens } = await import("../src/lib/admin-api.ts");
auth.deregister();

const previousEndpoint = process.env.STATION_GRAPHQL_URL;
beforeEach(() => { process.env.STATION_GRAPHQL_URL = "https://station.example.test/graphql"; });
afterEach(() => {
  if (previousEndpoint === undefined) delete process.env.STATION_GRAPHQL_URL;
  else process.env.STATION_GRAPHQL_URL = previousEndpoint;
});

test("an unconfigured Station endpoint never sends a request or supplies a default organization", async t => {
  delete process.env.STATION_GRAPHQL_URL;
  const fetch = t.mock.method(globalThis, "fetch", async () => Response.json({ data: {} }));
  assert.equal(await getOrganizations(), null);
  assert.equal(fetch.mock.callCount(), 0);
});


function rows(page, count) {
  return Array.from({ length: count }, (_, index) => ({
    id: String(page * 100 + index), name: "Test organization", status: "ACTIVE",
  }));
}

test("reads bounded pages and deduplicates membership IDs across consecutive reads", async t => {
  const pages = [];
  t.mock.method(globalThis, "fetch", async (_url, options) => {
    const { query, variables } = JSON.parse(options.body);
    assert.match(query, /organizations\(page: \$page, size: \$size\)/);
    assert.equal(variables.size, 100);
    pages.push(variables.page);
    const organizations = variables.page === 0 ? rows(0, 100) : [rows(0, 100)[99], ...rows(1, 2)];
    return Response.json({ data: { organizations } });
  });
  const result = await getOrganizations();
  assert.deepEqual(pages, [0, 1]);
  assert.deepEqual(result.map(org => org.id), Array.from({ length: 102 }, (_, i) => String(i)));
});

test("a later unavailable page invalidates the entire list", async t => {
  t.mock.method(globalThis, "fetch", async (_url, options) => {
    const { page } = JSON.parse(options.body).variables;
    return page === 0 ? Response.json({ data: { organizations: rows(0, 100) } }) : new Response(null, { status: 503 });
  });
  assert.equal(await getOrganizations(), null);
});

test("retains the legacy 500-record bound", async t => {
  const pages = [];
  t.mock.method(globalThis, "fetch", async (_url, options) => {
    const { page } = JSON.parse(options.body).variables;
    pages.push(page);
    return Response.json({ data: { organizations: rows(page, 100) } });
  });
  assert.equal((await getOrganizations()).length, 500);
  assert.deepEqual(pages, [0, 1, 2, 3, 4]);
});


test("administrative client responses distinguish unavailable from a successful empty list", async t => {
  const request = t.mock.method(globalThis, "fetch", async () => new Response(null, { status: 403 }));
  const org = "fixture";
  assert.deepEqual(await Promise.all([
    getSites(org), getOrganizationMembers(org), getAdministrativeAuditEvents(org), getAuthorizationTokens(org),
  ]), [null, null, null, null]);

  request.mock.mockImplementation(async () => Response.json({ data: { sites: [] } }));
  assert.deepEqual(await getSites(org), []);

  request.mock.mockImplementation(async () => Response.json({ data: { sites: [{ organizationId: "foreign" }] } }));
  assert.equal(await getSites(org), null);
});
