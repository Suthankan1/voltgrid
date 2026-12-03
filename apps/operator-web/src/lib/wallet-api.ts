import { getAuthHeaders } from "./auth";
import {
  interpretWalletStatus,
  type WalletAccountLike,
  type WalletStatusLike,
} from "./wallet-policy";

export type WalletSnapshot =
  | {
      state: "live";
      status: WalletStatusLike;
      account: WalletAccountLike | null;
      ownerSubjectId: string | null;
      gateDetail: string;
    }
  | {
      state: "unavailable";
      message: string;
      ownerSubjectId: string | null;
      gateDetail: string;
    };

const STATUS_QUERY = `
  query OperatorWalletStatus($organizationId: ID!) {
    walletStatus(organizationId: $organizationId) {
      liveMode
      liveMoneyMovementAllowed
      sandboxLedgerAllowed
    }
  }
`;

const STATUS_WITH_OWNER_QUERY = `
  query OperatorWalletStatusWithOwner($organizationId: ID!, $ownerSubjectId: String!) {
    walletStatus(organizationId: $organizationId) {
      liveMode
      liveMoneyMovementAllowed
      sandboxLedgerAllowed
    }
    walletAccountByOwner(organizationId: $organizationId, ownerSubjectId: $ownerSubjectId) {
      id
      organizationId
      ownerSubjectId
      availableBalanceLkr
      heldBalanceLkr
      status
      liveMoneyMovementAuthorized
      note
      version
      createdAt
      updatedAt
    }
  }
`;

export function resolveWalletOwnerSubjectId(): string | null {
  const raw =
    typeof process !== "undefined" && process.env?.OPERATOR_WALLET_OWNER_SUBJECT_ID
      ? process.env.OPERATOR_WALLET_OWNER_SUBJECT_ID.trim()
      : "";
  return raw || null;
}

function parseStatus(value: unknown): WalletStatusLike | null {
  if (value === null || typeof value !== "object" || Array.isArray(value)) return null;
  const node = value as Record<string, unknown>;
  if (
    typeof node.liveMode !== "string" ||
    typeof node.liveMoneyMovementAllowed !== "boolean" ||
    typeof node.sandboxLedgerAllowed !== "boolean"
  ) {
    return null;
  }
  return {
    liveMode: node.liveMode,
    liveMoneyMovementAllowed: node.liveMoneyMovementAllowed,
    sandboxLedgerAllowed: node.sandboxLedgerAllowed,
  };
}

function parseAccount(value: unknown): WalletAccountLike | null {
  if (value === null || value === undefined) return null;
  if (typeof value !== "object" || Array.isArray(value)) return null;
  const node = value as Record<string, unknown>;
  if (
    typeof node.id !== "string" ||
    typeof node.organizationId !== "string" ||
    typeof node.ownerSubjectId !== "string" ||
    typeof node.availableBalanceLkr !== "string" ||
    typeof node.heldBalanceLkr !== "string" ||
    typeof node.status !== "string" ||
    typeof node.liveMoneyMovementAuthorized !== "boolean" ||
    typeof node.note !== "string" ||
    typeof node.version !== "number" ||
    typeof node.createdAt !== "string" ||
    typeof node.updatedAt !== "string"
  ) {
    return null;
  }
  return {
    id: node.id,
    organizationId: node.organizationId,
    ownerSubjectId: node.ownerSubjectId,
    availableBalanceLkr: node.availableBalanceLkr,
    heldBalanceLkr: node.heldBalanceLkr,
    status: node.status,
    liveMoneyMovementAuthorized: node.liveMoneyMovementAuthorized,
    note: node.note,
    version: node.version,
    createdAt: node.createdAt,
    updatedAt: node.updatedAt,
  };
}

/**
 * Loads PAY-04 wallet gates from Station GraphQL.
 * Optional owner probe via OPERATOR_WALLET_OWNER_SUBJECT_ID.
 */
export async function getWalletSnapshot(
  organizationId?: string | null,
): Promise<WalletSnapshot> {
  const withheld = interpretWalletStatus(null);
  const org = typeof organizationId === "string" ? organizationId.trim() : "";
  const ownerSubjectId = resolveWalletOwnerSubjectId();

  if (!org) {
    return {
      state: "unavailable",
      message: "Organization context is required to load wallet status.",
      ownerSubjectId,
      gateDetail: withheld.detail,
    };
  }

  const endpoint = process.env.STATION_GRAPHQL_URL;
  if (!endpoint) {
    return {
      state: "unavailable",
      message: "Station API is not configured.",
      ownerSubjectId,
      gateDetail: withheld.detail,
    };
  }

  try {
    const useOwner = ownerSubjectId !== null;
    const response = await fetch(endpoint, {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
        ...(await getAuthHeaders()),
      },
      body: JSON.stringify({
        query: useOwner ? STATUS_WITH_OWNER_QUERY : STATUS_QUERY,
        variables: useOwner
          ? { organizationId: org, ownerSubjectId }
          : { organizationId: org },
      }),
      cache: "no-store",
      redirect: "error",
      signal: AbortSignal.timeout(5000),
    });

    if (!response.ok) {
      return {
        state: "unavailable",
        message: "Wallet status could not be loaded. Try again shortly.",
        ownerSubjectId,
        gateDetail: withheld.detail,
      };
    }

    const payload = (await response.json()) as {
      data?: { walletStatus?: unknown; walletAccountByOwner?: unknown };
      errors?: Array<{ message?: string }>;
    };

    if (Array.isArray(payload.errors) && payload.errors.length > 0) {
      return {
        state: "unavailable",
        message: "Wallet status could not be loaded. Try again shortly.",
        ownerSubjectId,
        gateDetail: withheld.detail,
      };
    }

    const status = parseStatus(payload.data?.walletStatus);
    if (!status) {
      return {
        state: "unavailable",
        message: "Wallet status could not be loaded. Try again shortly.",
        ownerSubjectId,
        gateDetail: withheld.detail,
      };
    }

    let account: WalletAccountLike | null = null;
    if (useOwner && payload.data?.walletAccountByOwner !== undefined) {
      if (payload.data.walletAccountByOwner === null) {
        account = null;
      } else {
        account = parseAccount(payload.data.walletAccountByOwner);
        if (!account) {
          return {
            state: "unavailable",
            message: "Wallet account payload was malformed.",
            ownerSubjectId,
            gateDetail: interpretWalletStatus(status).detail,
          };
        }
      }
    }

    return {
      state: "live",
      status,
      account,
      ownerSubjectId,
      gateDetail: interpretWalletStatus(status).detail,
    };
  } catch {
    return {
      state: "unavailable",
      message: "Wallet status could not be loaded. Try again shortly.",
      ownerSubjectId,
      gateDetail: withheld.detail,
    };
  }
}
