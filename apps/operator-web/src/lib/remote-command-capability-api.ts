import { getAuthHeaders } from "./auth";
import {
  DISABLED_REMOTE_COMMAND_CAPABILITY_STATUS,
  interpretRemoteCommandCapabilityStatus,
  validRemoteCommandCapabilityStatus,
  type RemoteCommandCapabilityStatusSnapshot,
} from "./remote-command-capability-policy";

export type {
  RemoteCommandCapabilityStatusPayload,
  RemoteCommandCapabilityStatusSnapshot,
} from "./remote-command-capability-policy";
export {
  DISABLED_REMOTE_COMMAND_CAPABILITY_STATUS,
  interpretRemoteCommandCapabilityStatus,
  validRemoteCommandCapabilityStatus,
} from "./remote-command-capability-policy";

/**
 * OPS-01 GraphQL product surface from Station (`remoteCommandCapabilityStatus`).
 * Unlock/reset/ChangeAvailability/firmware stay DISABLED; CommercialActivationGate unwired.
 */

const CAPABILITY_STATUS_QUERY = `
  query OperatorRemoteCommandCapabilityStatus($organizationId: ID!) {
    remoteCommandCapabilityStatus(organizationId: $organizationId) {
      startStopCapabilityGated
      unlockEnabled
      resetEnabled
      changeAvailabilityEnabled
      firmwareUpdateEnabled
      commercialActivationWired
    }
  }
`;

export async function getRemoteCommandCapabilityStatus(
  organizationId: string | null | undefined,
): Promise<RemoteCommandCapabilityStatusSnapshot> {
  const org = typeof organizationId === "string" ? organizationId.trim() : "";
  if (!org) {
    return {
      state: "missing",
      status: DISABLED_REMOTE_COMMAND_CAPABILITY_STATUS,
      message: "Organization context is required to load remote-command capability status.",
    };
  }

  const endpoint = process.env.STATION_GRAPHQL_URL;
  if (!endpoint) {
    return {
      state: "unavailable",
      status: DISABLED_REMOTE_COMMAND_CAPABILITY_STATUS,
      message: "Station API is not configured.",
    };
  }

  try {
    const response = await fetch(endpoint, {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
        ...(await getAuthHeaders()),
      },
      body: JSON.stringify({
        query: CAPABILITY_STATUS_QUERY,
        variables: { organizationId: org },
      }),
      cache: "no-store",
      redirect: "error",
      signal: AbortSignal.timeout(5000),
    });

    if (!response.ok) {
      return {
        state: "unavailable",
        status: DISABLED_REMOTE_COMMAND_CAPABILITY_STATUS,
        message: `Station API returned HTTP ${response.status}.`,
      };
    }

    const payload = (await response.json()) as {
      data?: { remoteCommandCapabilityStatus?: unknown };
      errors?: Array<{ message?: string }>;
    };

    const raw = payload.data?.remoteCommandCapabilityStatus;
    if (!validRemoteCommandCapabilityStatus(raw) || payload.errors?.length) {
      return {
        state: "unavailable",
        status: DISABLED_REMOTE_COMMAND_CAPABILITY_STATUS,
        message: "Remote-command capability status could not be loaded.",
      };
    }

    const interpreted = interpretRemoteCommandCapabilityStatus(raw);
    return { state: "live", status: interpreted.status };
  } catch {
    return {
      state: "unavailable",
      status: DISABLED_REMOTE_COMMAND_CAPABILITY_STATUS,
      message: "Station API could not be reached for capability status.",
    };
  }
}
