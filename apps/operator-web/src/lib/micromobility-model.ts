import type {
  MicromobilityEvseCapability,
  MicromobilitySnapshot,
} from "./micromobility-api";
import {
  interpretMicromobilityStatus,
  mayActivateBatterySwap,
  type MicromobilityGateInterpretation,
} from "./micromobility-policy";

export type MicromobilityAvailability =
  | "live"
  | "unavailable"
  | "empty"
  | "needs-evse";

export type MicromobilityCapabilityPresentation = {
  id: string;
  status: string;
  stationLabel: string;
  vehicleClass: string;
  connectorType: string;
  supportsCharging: boolean;
  supportsBatterySwapClaim: boolean;
  supportsBatterySwapHonest: boolean;
  capabilitySource: string;
  verifiedAt: string | null;
  createdAt: string;
};

export type MicromobilityPresentationModel = {
  availability: MicromobilityAvailability;
  errorMessage: string | null;
  gate: MicromobilityGateInterpretation;
  stationId: string | null;
  evseId: number | null;
  capabilityCount: number | null;
  items: MicromobilityCapabilityPresentation[];
};

function toItem(
  capability: MicromobilityEvseCapability,
): MicromobilityCapabilityPresentation {
  return {
    id: capability.id,
    status: capability.status,
    stationLabel: `${capability.stationId} · EVSE ${capability.evseId}`,
    vehicleClass: capability.supportedVehicleClass,
    connectorType: capability.connectorType,
    supportsCharging: capability.supportsCharging,
    supportsBatterySwapClaim: capability.supportsBatterySwap,
    supportsBatterySwapHonest:
      mayActivateBatterySwap() && capability.supportsBatterySwap,
    capabilitySource: capability.capabilitySource,
    verifiedAt: capability.verifiedAt,
    createdAt: capability.createdAt,
  };
}

/**
 * Builds MIC-01 micromobility presentation without inventing battery-swap
 * activation.
 */
export function buildMicromobilityModel(
  snapshot: MicromobilitySnapshot,
): MicromobilityPresentationModel {
  if (snapshot.state === "unavailable") {
    return {
      availability: "unavailable",
      errorMessage: snapshot.message,
      gate: interpretMicromobilityStatus(null),
      stationId: null,
      evseId: null,
      capabilityCount: null,
      items: [],
    };
  }

  const gate = interpretMicromobilityStatus(snapshot.status);
  if (!snapshot.stationId || snapshot.evseId === null) {
    return {
      availability: "needs-evse",
      errorMessage: null,
      gate,
      stationId: null,
      evseId: null,
      capabilityCount: null,
      items: [],
    };
  }

  if (snapshot.capabilities.length === 0) {
    return {
      availability: "empty",
      errorMessage: null,
      gate,
      stationId: snapshot.stationId,
      evseId: snapshot.evseId,
      capabilityCount: 0,
      items: [],
    };
  }

  return {
    availability: "live",
    errorMessage: null,
    gate,
    stationId: snapshot.stationId,
    evseId: snapshot.evseId,
    capabilityCount: snapshot.capabilities.length,
    items: snapshot.capabilities.map(toItem),
  };
}
