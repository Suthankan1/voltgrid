"use server";

import { getAuthHeaders } from "./auth";
import {
  evaluateDriverStartTransaction,
  evaluateDriverStopTransaction,
} from "./driver-command-api";
import {
  presentDriverCommandDecision,
  presentDriverCommandFailure,
  type DriverCommandPresentation,
} from "./driver-command-model";
import { maySubmitLiveRemoteCommand } from "./driver-command-policy";

export type DriverCommandActionResult = DriverCommandPresentation;

function requireNonEmpty(value: string, label: string): string {
  const trimmed = value.trim();
  if (!trimmed) {
    throw new Error(`${label} is required`);
  }
  return trimmed;
}

/**
 * DRV-04 evaluate start — calls Station GraphQL then fail-closed presentation.
 * Never claims physical LIVE; mayObserveAsLive stays false.
 */
export async function evaluateDriverStartAction(input: {
  organizationId: string;
  stationId: string;
  evseId: number;
  idempotencyKey: string;
}): Promise<DriverCommandActionResult> {
  if (maySubmitLiveRemoteCommand()) {
    return presentDriverCommandFailure(
      "Live remote start/stop gate unexpectedly enabled — refusing evaluate.",
    );
  }
  try {
    const authHeaders = await getAuthHeaders();
    const organizationId = authHeaders["X-Tenant-Id"];
    if (!organizationId || input.organizationId !== organizationId) {
      return presentDriverCommandFailure("An active session for this organization is required.");
    }
    const stationId = requireNonEmpty(input.stationId, "stationId");
    const idempotencyKey = requireNonEmpty(input.idempotencyKey, "idempotencyKey");
    if (!Number.isFinite(input.evseId) || input.evseId <= 0) {
      return presentDriverCommandFailure("evseId must be a positive integer");
    }
    const payload = await evaluateDriverStartTransaction(
      {
        organizationId,
        stationId,
        evseId: input.evseId,
        idempotencyKey,
      },
      authHeaders,
    );
    return presentDriverCommandDecision(payload);
  } catch (error) {
    return presentDriverCommandFailure(
      error instanceof Error ? error.message : "Start evaluate failed",
    );
  }
}

/**
 * DRV-04 evaluate stop — same fail-closed presentation as start.
 */
export async function evaluateDriverStopAction(input: {
  organizationId: string;
  stationId: string;
  ownedSessionTransactionId: string;
  idempotencyKey: string;
}): Promise<DriverCommandActionResult> {
  if (maySubmitLiveRemoteCommand()) {
    return presentDriverCommandFailure(
      "Live remote start/stop gate unexpectedly enabled — refusing evaluate.",
    );
  }
  try {
    const authHeaders = await getAuthHeaders();
    const organizationId = authHeaders["X-Tenant-Id"];
    if (!organizationId || input.organizationId !== organizationId) {
      return presentDriverCommandFailure("An active session for this organization is required.");
    }
    const stationId = requireNonEmpty(input.stationId, "stationId");
    const ownedSessionTransactionId = requireNonEmpty(
      input.ownedSessionTransactionId,
      "ownedSessionTransactionId",
    );
    const idempotencyKey = requireNonEmpty(input.idempotencyKey, "idempotencyKey");
    const payload = await evaluateDriverStopTransaction(
      {
        organizationId,
        stationId,
        ownedSessionTransactionId,
        idempotencyKey,
      },
      authHeaders,
    );
    return presentDriverCommandDecision(payload);
  } catch (error) {
    return presentDriverCommandFailure(
      error instanceof Error ? error.message : "Stop evaluate failed",
    );
  }
}
