import type { FleetPortalSnapshot, FleetRecord } from "./fleet-portal-api";
import {
  interpretFleetPortalStatus,
  type FleetPortalGateInterpretation,
} from "./fleet-portal-policy";

export type FleetPortalAvailability = "live" | "unavailable" | "empty";

export type FleetListItemPresentation = {
  id: string;
  name: string;
  status: string;
  organizationId: string;
  updatedAt: string;
};

export type FleetPortalPresentationModel = {
  availability: FleetPortalAvailability;
  errorMessage: string | null;
  portalGate: FleetPortalGateInterpretation;
  fleetCount: number | null;
  items: FleetListItemPresentation[];
};

function toListItem(fleet: FleetRecord): FleetListItemPresentation {
  return {
    id: fleet.id,
    name: fleet.name,
    status: fleet.status,
    organizationId: fleet.organizationId,
    updatedAt: fleet.updatedAt,
  };
}

/**
 * Builds FLT-01 fleet portal presentation without inventing finance or readiness.
 */
export function buildFleetPortalModel(
  snapshot: FleetPortalSnapshot,
): FleetPortalPresentationModel {
  if (snapshot.state === "unavailable") {
    return {
      availability: "unavailable",
      errorMessage: snapshot.message,
      portalGate: interpretFleetPortalStatus(null),
      fleetCount: null,
      items: [],
    };
  }

  const portalGate = interpretFleetPortalStatus(snapshot.portalStatus);
  if (snapshot.fleets.length === 0) {
    return {
      availability: "empty",
      errorMessage: null,
      portalGate,
      fleetCount: 0,
      items: [],
    };
  }

  return {
    availability: "live",
    errorMessage: null,
    portalGate,
    fleetCount: snapshot.fleets.length,
    items: snapshot.fleets.map(toListItem),
  };
}
