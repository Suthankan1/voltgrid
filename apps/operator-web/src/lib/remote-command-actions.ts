"use server";

import { revalidatePath } from "next/cache";
import {
  requestStartTransactionAction,
  requestStopTransactionAction,
} from "./station-api";

export async function submitRemoteStart(formData: FormData): Promise<void> {
  const stationId = String(formData.get("stationId") ?? "");
  const organizationIdRaw = String(formData.get("organizationId") ?? "");
  const evseId = Number(formData.get("evseId"));
  const idToken = String(formData.get("idToken") ?? "").trim();
  if (!stationId || !Number.isSafeInteger(evseId) || evseId <= 0 || !idToken) {
    throw new Error("Station, EVSE, and id token are required for remote start.");
  }
  await requestStartTransactionAction({
    stationId,
    organizationId: organizationIdRaw || null,
    evseId,
    idToken,
    idempotencyKey: `ops-ui-start-${stationId}-${evseId}-${Date.now()}`,
  });
  revalidatePath(`/stations/${encodeURIComponent(stationId)}`);
}

export async function submitRemoteStop(formData: FormData): Promise<void> {
  const stationId = String(formData.get("stationId") ?? "");
  const organizationIdRaw = String(formData.get("organizationId") ?? "");
  const transactionId = String(formData.get("transactionId") ?? "").trim();
  if (!stationId || !transactionId) {
    throw new Error("Station and transaction are required for remote stop.");
  }
  await requestStopTransactionAction({
    stationId,
    organizationId: organizationIdRaw || null,
    transactionId,
    idempotencyKey: `ops-ui-stop-${stationId}-${transactionId}-${Date.now()}`,
  });
  revalidatePath(`/stations/${encodeURIComponent(stationId)}`);
}
