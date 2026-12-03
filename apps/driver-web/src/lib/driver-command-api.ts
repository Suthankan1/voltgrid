import type { DriverCommandDecisionPayload } from "./driver-command-policy";

/** Resolve Station GraphQL endpoint; empty means evaluate chrome stays unavailable. */
export function resolveStationGraphQlEndpoint(): string {
  return typeof process !== "undefined" && process.env?.STATION_GRAPHQL_URL
    ? process.env.STATION_GRAPHQL_URL.trim()
    : "";
}

const DRIVER_START_MUTATION = `
mutation DriverRequestStartTransaction($input: DriverRequestStartInput!) {
  driverRequestStartTransaction(input: $input) {
    disposition
    dispatchMode
    action
    stationId
    evseId
    idempotencyKey
    commandId
    detail
    dispatched
  }
}
`;

const DRIVER_STOP_MUTATION = `
mutation DriverRequestStopTransaction($input: DriverRequestStopInput!) {
  driverRequestStopTransaction(input: $input) {
    disposition
    dispatchMode
    action
    stationId
    evseId
    idempotencyKey
    commandId
    detail
    dispatched
  }
}
`;

export type DriverRequestStartInput = {
  organizationId: string;
  stationId: string;
  evseId: number;
  idempotencyKey: string;
};

export type DriverRequestStopInput = {
  organizationId: string;
  stationId: string;
  ownedSessionTransactionId: string;
  idempotencyKey: string;
};

async function postStationGraphQl(
  endpoint: string,
  query: string,
  field: string,
  input: DriverRequestStartInput | DriverRequestStopInput,
  headers?: HeadersInit,
): Promise<DriverCommandDecisionPayload> {
  const requestHeaders = new Headers(headers);
  if (!requestHeaders.get("authorization") || requestHeaders.get("x-tenant-id") !== input.organizationId) {
    throw new Error("An active session for this organization is required.");
  }
  requestHeaders.set("content-type", "application/json");

  try {
    const response = await fetch(endpoint, {
      method: "POST",
      headers: requestHeaders,
      body: JSON.stringify({ query, variables: { input } }),
      cache: "no-store",
      redirect: "error",
      signal: AbortSignal.timeout(8000),
    });
    if (!response.ok) throw new Error("Station command request failed.");
    const body = (await response.json()) as {
      data?: Record<string, DriverCommandDecisionPayload>;
      errors?: unknown;
    } | null;
    const decision = body?.data?.[field];
    if (
      (body?.errors !== undefined && (!Array.isArray(body.errors) || body.errors.length > 0)) ||
      typeof decision?.disposition !== "string" ||
      typeof decision.dispatchMode !== "string" ||
      typeof decision.action !== "string" ||
      typeof decision.dispatched !== "boolean" ||
      decision.stationId !== input.stationId ||
      decision.idempotencyKey !== input.idempotencyKey ||
      (decision.commandId != null && typeof decision.commandId !== "string")
    ) {
      throw new Error("Station command response was invalid.");
    }
    return decision;
  } catch {
    throw new Error("Station command could not be confirmed.");
  }
}

/** DRV-04 driver start mutation client (sandbox/SIMULATOR path; live gates stay off). */
export async function driverRequestStartTransaction(
  endpoint: string,
  input: DriverRequestStartInput,
  headers?: HeadersInit,
): Promise<DriverCommandDecisionPayload> {
  return postStationGraphQl(endpoint, DRIVER_START_MUTATION, "driverRequestStartTransaction", input, headers);
}

/** DRV-04 driver stop mutation client (sandbox/SIMULATOR path; live gates stay off). */
export async function driverRequestStopTransaction(
  endpoint: string,
  input: DriverRequestStopInput,
  headers?: HeadersInit,
): Promise<DriverCommandDecisionPayload> {
  return postStationGraphQl(endpoint, DRIVER_STOP_MUTATION, "driverRequestStopTransaction", input, headers);
}

/**
 * Start evaluate. Uses STATION_GRAPHQL_URL + session-derived headers only.
 * Presentation must still refuse LIVE claims via interpretDriverCommandDecision.
 */
export async function evaluateDriverStartTransaction(
  input: DriverRequestStartInput,
  authHeaders?: Record<string, string>,
): Promise<DriverCommandDecisionPayload> {
  const endpoint = resolveStationGraphQlEndpoint();
  if (!endpoint) {
    throw new Error("Station API is not configured.");
  }
  return driverRequestStartTransaction(endpoint, input, authHeaders);
}

/** Session-wired stop evaluate — same fail-closed presentation rules as start. */
export async function evaluateDriverStopTransaction(
  input: DriverRequestStopInput,
  authHeaders?: Record<string, string>,
): Promise<DriverCommandDecisionPayload> {
  const endpoint = resolveStationGraphQlEndpoint();
  if (!endpoint) {
    throw new Error("Station API is not configured.");
  }
  return driverRequestStopTransaction(endpoint, input, authHeaders);
}
