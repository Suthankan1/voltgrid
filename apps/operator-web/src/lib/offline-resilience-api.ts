import { getAuthHeaders } from "./auth";
import {
  interpretOfflineResilienceStatus,
  type OfflineResilienceStatusLike,
} from "./offline-resilience-policy";

export type OfflineDisconnectDisposition = {
  markPendingCommandUncertain: boolean;
  queueReconciliationCandidate: boolean;
  allowRemoteCommandDispatch: boolean;
  allowUniversalOfflineStart: boolean;
  billingPosture: string;
  detail: string;
};

export type OfflineResilienceSnapshot =
  | {
      state: "live";
      status: OfflineResilienceStatusLike;
      disposition: OfflineDisconnectDisposition | null;
      probeCommandStatus: string | null;
      gateInterpretation: ReturnType<typeof interpretOfflineResilienceStatus>;
    }
  | {
      state: "unavailable";
      message: string;
      probeCommandStatus: string | null;
      gateInterpretation: ReturnType<typeof interpretOfflineResilienceStatus>;
    };

const STATUS_QUERY = `
  query OperatorOfflineResilienceStatus($organizationId: ID!) {
    offlineResilienceStatus(organizationId: $organizationId) {
      chargerOfflineCapabilityMode
      liveHardwareDispatchMode
      universalOfflineStartAllowed
      remoteCommandWhileOfflineAllowed
      localOfflineAuthorizationAllowed
    }
  }
`;

const STATUS_WITH_DISPOSITION_QUERY = `
  query OperatorOfflineResilienceWithDisposition(
    $organizationId: ID!
    $commandStatus: OfflineCommandStatus!
    $transactionId: ID
  ) {
    offlineResilienceStatus(organizationId: $organizationId) {
      chargerOfflineCapabilityMode
      liveHardwareDispatchMode
      universalOfflineStartAllowed
      remoteCommandWhileOfflineAllowed
      localOfflineAuthorizationAllowed
    }
    offlineDisconnectDisposition(
      input: {
        organizationId: $organizationId
        commandStatus: $commandStatus
        transactionId: $transactionId
      }
    ) {
      markPendingCommandUncertain
      queueReconciliationCandidate
      allowRemoteCommandDispatch
      allowUniversalOfflineStart
      billingPosture
      detail
    }
  }
`;

const COMMAND_STATUSES = new Set([
  "REQUESTED",
  "PENDING",
  "ACCEPTED",
  "REJECTED",
  "TIMED_OUT",
  "UNCERTAIN",
  "OBSERVED",
]);

export function resolveOfflineProbeCommandStatus(): string | null {
  const raw =
    typeof process !== "undefined" && process.env?.OPERATOR_OFFLINE_PROBE_COMMAND_STATUS
      ? process.env.OPERATOR_OFFLINE_PROBE_COMMAND_STATUS.trim().toUpperCase()
      : "";
  if (!raw) return null;
  return COMMAND_STATUSES.has(raw) ? raw : null;
}

export function resolveOfflineProbeTransactionId(): string | null {
  const raw =
    typeof process !== "undefined" && process.env?.OPERATOR_OFFLINE_PROBE_TRANSACTION_ID
      ? process.env.OPERATOR_OFFLINE_PROBE_TRANSACTION_ID.trim()
      : "";
  return raw || null;
}

function parseStatus(value: unknown): OfflineResilienceStatusLike | null {
  if (value === null || typeof value !== "object" || Array.isArray(value)) return null;
  const node = value as Record<string, unknown>;
  if (
    typeof node.chargerOfflineCapabilityMode !== "string" ||
    typeof node.liveHardwareDispatchMode !== "string" ||
    typeof node.universalOfflineStartAllowed !== "boolean" ||
    typeof node.remoteCommandWhileOfflineAllowed !== "boolean" ||
    typeof node.localOfflineAuthorizationAllowed !== "boolean"
  ) {
    return null;
  }
  return {
    chargerOfflineCapabilityMode: node.chargerOfflineCapabilityMode,
    liveHardwareDispatchMode: node.liveHardwareDispatchMode,
    universalOfflineStartAllowed: node.universalOfflineStartAllowed,
    remoteCommandWhileOfflineAllowed: node.remoteCommandWhileOfflineAllowed,
    localOfflineAuthorizationAllowed: node.localOfflineAuthorizationAllowed,
  };
}

function parseDisposition(value: unknown): OfflineDisconnectDisposition | null {
  if (value === null || typeof value !== "object" || Array.isArray(value)) return null;
  const node = value as Record<string, unknown>;
  if (
    typeof node.markPendingCommandUncertain !== "boolean" ||
    typeof node.queueReconciliationCandidate !== "boolean" ||
    typeof node.allowRemoteCommandDispatch !== "boolean" ||
    typeof node.allowUniversalOfflineStart !== "boolean" ||
    typeof node.billingPosture !== "string" ||
    typeof node.detail !== "string"
  ) {
    return null;
  }
  return {
    markPendingCommandUncertain: node.markPendingCommandUncertain,
    queueReconciliationCandidate: node.queueReconciliationCandidate,
    allowRemoteCommandDispatch: node.allowRemoteCommandDispatch,
    allowUniversalOfflineStart: node.allowUniversalOfflineStart,
    billingPosture: node.billingPosture,
    detail: node.detail,
  };
}

/**
 * Loads OPS-05 offline resilience gates from Station GraphQL.
 * Optional disposition probe uses OPERATOR_OFFLINE_PROBE_COMMAND_STATUS.
 */
export async function getOfflineResilienceSnapshot(
  organizationId?: string | null,
): Promise<OfflineResilienceSnapshot> {
  const unavailableGate = interpretOfflineResilienceStatus(null);
  const org = typeof organizationId === "string" ? organizationId.trim() : "";
  const probeCommandStatus = resolveOfflineProbeCommandStatus();
  const probeTransactionId = resolveOfflineProbeTransactionId();

  if (!org) {
    return {
      state: "unavailable",
      message: "Organization context is required to load offline resilience status.",
      probeCommandStatus,
      gateInterpretation: unavailableGate,
    };
  }

  const endpoint = process.env.STATION_GRAPHQL_URL;
  if (!endpoint) {
    return {
      state: "unavailable",
      message: "Station API is not configured.",
      probeCommandStatus,
      gateInterpretation: unavailableGate,
    };
  }

  try {
    const useDisposition = probeCommandStatus !== null;
    const response = await fetch(endpoint, {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
        ...(await getAuthHeaders()),
      },
      body: JSON.stringify({
        query: useDisposition ? STATUS_WITH_DISPOSITION_QUERY : STATUS_QUERY,
        variables: useDisposition
          ? {
              organizationId: org,
              commandStatus: probeCommandStatus,
              transactionId: probeTransactionId,
            }
          : { organizationId: org },
      }),
      cache: "no-store",
      redirect: "error",
      signal: AbortSignal.timeout(5000),
    });

    if (!response.ok) {
      return {
        state: "unavailable",
        message: "Offline resilience could not be loaded. Try again shortly.",
        probeCommandStatus,
        gateInterpretation: unavailableGate,
      };
    }

    const payload = (await response.json()) as {
      data?: {
        offlineResilienceStatus?: unknown;
        offlineDisconnectDisposition?: unknown;
      };
      errors?: Array<{ message?: string }>;
    };

    if (Array.isArray(payload.errors) && payload.errors.length > 0) {
      return {
        state: "unavailable",
        message: "Offline resilience could not be loaded. Try again shortly.",
        probeCommandStatus,
        gateInterpretation: unavailableGate,
      };
    }

    const status = parseStatus(payload.data?.offlineResilienceStatus);
    if (!status) {
      return {
        state: "unavailable",
        message: "Offline resilience could not be loaded. Try again shortly.",
        probeCommandStatus,
        gateInterpretation: unavailableGate,
      };
    }

    let disposition: OfflineDisconnectDisposition | null = null;
    if (useDisposition) {
      disposition = parseDisposition(payload.data?.offlineDisconnectDisposition);
      if (!disposition) {
        return {
          state: "unavailable",
          message: "Offline disconnect disposition could not be loaded. Try again shortly.",
          probeCommandStatus,
          gateInterpretation: interpretOfflineResilienceStatus(status),
        };
      }
    }

    return {
      state: "live",
      status,
      disposition,
      probeCommandStatus,
      gateInterpretation: interpretOfflineResilienceStatus(status),
    };
  } catch {
    return {
      state: "unavailable",
      message: "Offline resilience could not be loaded. Try again shortly.",
      probeCommandStatus,
      gateInterpretation: unavailableGate,
    };
  }
}
