import type { DriverCommandDecisionPayload } from "./driver-command-policy";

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

type GraphQlError = { message?: string };

async function postStationGraphQl<T>(
  endpoint: string,
  query: string,
  variables: Record<string, unknown>,
  headers?: HeadersInit,
): Promise<T> {
  const response = await fetch(endpoint, {
    method: "POST",
    headers: {
      "content-type": "application/json",
      ...(headers ?? {}),
    },
    body: JSON.stringify({ query, variables }),
  });
  if (!response.ok) {
    throw new Error(`station GraphQL HTTP ${response.status}`);
  }
  const body = (await response.json()) as {
    data?: T;
    errors?: GraphQlError[];
  };
  if (body.errors?.length) {
    throw new Error(body.errors.map((e) => e.message ?? "GraphQL error").join("; "));
  }
  if (!body.data) {
    throw new Error("station GraphQL returned empty data");
  }
  return body.data;
}

/** DRV-04 driver start mutation client (sandbox/SIMULATOR path; live gates stay off). */
export async function driverRequestStartTransaction(
  endpoint: string,
  input: DriverRequestStartInput,
  headers?: HeadersInit,
): Promise<DriverCommandDecisionPayload> {
  const data = await postStationGraphQl<{
    driverRequestStartTransaction: DriverCommandDecisionPayload;
  }>(endpoint, DRIVER_START_MUTATION, { input }, headers);
  return data.driverRequestStartTransaction;
}

/** DRV-04 driver stop mutation client (sandbox/SIMULATOR path; live gates stay off). */
export async function driverRequestStopTransaction(
  endpoint: string,
  input: DriverRequestStopInput,
  headers?: HeadersInit,
): Promise<DriverCommandDecisionPayload> {
  const data = await postStationGraphQl<{
    driverRequestStopTransaction: DriverCommandDecisionPayload;
  }>(endpoint, DRIVER_STOP_MUTATION, { input }, headers);
  return data.driverRequestStopTransaction;
}
