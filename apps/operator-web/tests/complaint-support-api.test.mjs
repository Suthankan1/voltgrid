import { test, afterEach } from "node:test";
import assert from "node:assert/strict";
import { registerHooks } from "node:module";

const authStub = registerHooks({
  resolve(specifier, context, nextResolve) {
    if (specifier === "./auth") {
      return {
        url: "data:text/javascript,export const getAuthHeaders = async () => ({})",
        shortCircuit: true,
      };
    }
    return nextResolve(specifier, context);
  },
});

const { getComplaintSupportStatus, intakeComplaint } = await import(
  "../src/lib/complaint-support-api.ts"
);
authStub.deregister();

const originalFetch = globalThis.fetch;
const originalEndpoint = process.env.OPERATIONS_GRAPHQL_URL;

afterEach(() => {
  globalThis.fetch = originalFetch;
  if (originalEndpoint === undefined) delete process.env.OPERATIONS_GRAPHQL_URL;
  else process.env.OPERATIONS_GRAPHQL_URL = originalEndpoint;
});

test("missing configuration is unavailable for status and intake", async () => {
  delete process.env.OPERATIONS_GRAPHQL_URL;
  assert.equal((await getComplaintSupportStatus("org-1")).state, "unavailable");
  assert.equal(
    (
      await intakeComplaint({
        organizationId: "org-1",
        idempotencyKey: "k1",
        category: "OTHER",
        subject: "Subject",
      })
    ).state,
    "unavailable",
  );
});

test("status query returns fail-closed gate payload", async () => {
  process.env.OPERATIONS_GRAPHQL_URL = "http://localhost:8081/graphql";
  globalThis.fetch = async (_url, options) => {
    assert.equal(options.cache, "no-store");
    const body = JSON.parse(options.body);
    assert.match(body.query, /complaintSupportStatus/);
    assert.deepEqual(body.variables, { organizationId: "org-1" });
    return Response.json({
      data: {
        complaintSupportStatus: {
          partnerIntegrationMode: "DISABLED",
          messagingMode: "DISABLED",
          messagingEnabled: false,
          slaPolicyMode: "DISABLED",
          slaVerificationStatus: "UNVERIFIED_BY_COUNSEL",
          slaTimersEnabled: false,
        },
      },
    });
  };
  const snapshot = await getComplaintSupportStatus("org-1");
  assert.equal(snapshot.state, "live");
  assert.equal(snapshot.status.messagingEnabled, false);
  assert.equal(snapshot.status.slaTimersEnabled, false);
});

test("intake mutation returns durable reference codes", async () => {
  process.env.OPERATIONS_GRAPHQL_URL = "http://localhost:8081/graphql";
  globalThis.fetch = async (_url, options) => {
    const body = JSON.parse(options.body);
    assert.match(body.query, /intakeComplaint/);
    assert.equal(body.variables.input.category, "BILLING");
    assert.equal(body.variables.input.subject, "Overcharge");
    assert.deepEqual(body.variables.input.attachments, []);
    return Response.json({
      data: {
        intakeComplaint: {
          ticketId: "tkt_1",
          referenceCode: "CMP-42",
          status: "OPEN",
          slaTimersEnabled: false,
          messagingEnabled: false,
        },
      },
    });
  };
  const snapshot = await intakeComplaint({
    organizationId: "org-1",
    idempotencyKey: "idem-1",
    category: "BILLING",
    subject: "Overcharge",
  });
  assert.equal(snapshot.state, "accepted");
  assert.equal(snapshot.result.referenceCode, "CMP-42");
  assert.equal(snapshot.result.slaTimersEnabled, false);
});
