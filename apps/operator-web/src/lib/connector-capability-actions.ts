"use server";

import { revalidatePath } from "next/cache";
import {
  normalizeOptionalCapabilityText,
  normalizeOptionalPositiveNumber,
  normalizePowerType,
} from "./connector-capability-policy";
import { updateConnectorCapabilityAction } from "./station-api";

/**
 * CORE-03 operator metadata update. Hardware verification stays DISABLED;
 * blank fields submit as unknown (null). Supported-commands JSON is never invented here.
 */
export async function submitConnectorCapabilityUpdate(formData: FormData): Promise<void> {
  const stationId = String(formData.get("stationId") ?? "").trim();
  const organizationId = String(formData.get("organizationId") ?? "").trim();
  const evseId = Number(formData.get("evseId"));
  const connectorId = Number(formData.get("connectorId"));
  const expectedCapabilityVersion = Number(formData.get("expectedCapabilityVersion"));

  if (!stationId || !organizationId) {
    throw new Error("Station and organization are required to update connector capability.");
  }
  if (!Number.isSafeInteger(evseId) || evseId <= 0) {
    throw new Error("A valid EVSE id is required.");
  }
  if (!Number.isSafeInteger(connectorId) || connectorId <= 0) {
    throw new Error("A valid connector id is required.");
  }
  if (!Number.isSafeInteger(expectedCapabilityVersion) || expectedCapabilityVersion < 0) {
    throw new Error("expectedCapabilityVersion is required for optimistic concurrency.");
  }

  await updateConnectorCapabilityAction({
    organizationId,
    stationId,
    evseId,
    connectorId,
    connectorStandard: normalizeOptionalCapabilityText(
      String(formData.get("connectorStandard") ?? ""),
    ),
    powerType: normalizePowerType(String(formData.get("powerType") ?? "")),
    ratedCurrentAmps: normalizeOptionalPositiveNumber(
      String(formData.get("ratedCurrentAmps") ?? ""),
    ),
    ratedPowerKw: normalizeOptionalPositiveNumber(String(formData.get("ratedPowerKw") ?? "")),
    capabilitySource: normalizeOptionalCapabilityText(
      String(formData.get("capabilitySource") ?? ""),
    ),
    expectedCapabilityVersion,
  });

  revalidatePath(`/stations/${encodeURIComponent(stationId)}`);
}
