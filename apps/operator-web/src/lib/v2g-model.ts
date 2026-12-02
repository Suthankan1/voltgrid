import type { V2gEnrollment, V2gSnapshot } from "./v2g-api";
import {
  enrollmentEligible,
  exportWithinLimit,
  interpretV2gStatus,
  mayAuthorizeGridExport,
  type V2gGateInterpretation,
} from "./v2g-policy";

export type V2gAvailability = "live" | "unavailable" | "empty" | "needs-site";

export type V2gEnrollmentPresentation = {
  id: string;
  status: string;
  stationLabel: string;
  vehicleId: string;
  utilityProgramId: string;
  exportLabel: string;
  withinLimit: boolean;
  eligible: boolean;
  gridExportAuthorizedClaim: boolean;
  gridExportAuthorizedHonest: boolean;
  rationale: string;
  createdAt: string;
};

export type V2gPresentationModel = {
  availability: V2gAvailability;
  errorMessage: string | null;
  gate: V2gGateInterpretation;
  siteId: string | null;
  enrollmentCount: number | null;
  items: V2gEnrollmentPresentation[];
};

function toItem(enrollment: V2gEnrollment): V2gEnrollmentPresentation {
  return {
    id: enrollment.id,
    status: enrollment.status,
    stationLabel: `${enrollment.stationId} · EVSE ${enrollment.evseId}`,
    vehicleId: enrollment.vehicleId,
    utilityProgramId: enrollment.utilityProgramId,
    exportLabel: `${enrollment.plannedExportWatts} W / limit ${enrollment.exportLimitWatts} W`,
    withinLimit: exportWithinLimit(
      enrollment.plannedExportWatts,
      enrollment.exportLimitWatts,
    ),
    eligible: enrollmentEligible({
      driverOptIn: enrollment.driverOptIn,
      vehicleCompatible: enrollment.vehicleCompatible,
      evseCompatible: enrollment.evseCompatible,
      protocolSupportsBidirectional: enrollment.protocolSupportsBidirectional,
    }),
    gridExportAuthorizedClaim: enrollment.gridExportAuthorized,
    gridExportAuthorizedHonest:
      mayAuthorizeGridExport() && enrollment.gridExportAuthorized,
    rationale: enrollment.rationale,
    createdAt: enrollment.createdAt,
  };
}

/**
 * Builds ENR-04 V2G presentation without inventing grid export
 * or bidirectional dispatch authorization.
 */
export function buildV2gModel(snapshot: V2gSnapshot): V2gPresentationModel {
  if (snapshot.state === "unavailable") {
    return {
      availability: "unavailable",
      errorMessage: snapshot.message,
      gate: interpretV2gStatus(null),
      siteId: null,
      enrollmentCount: null,
      items: [],
    };
  }

  const gate = interpretV2gStatus(snapshot.status);
  if (!snapshot.siteId) {
    return {
      availability: "needs-site",
      errorMessage: null,
      gate,
      siteId: null,
      enrollmentCount: null,
      items: [],
    };
  }

  if (snapshot.enrollments.length === 0) {
    return {
      availability: "empty",
      errorMessage: null,
      gate,
      siteId: snapshot.siteId,
      enrollmentCount: 0,
      items: [],
    };
  }

  return {
    availability: "live",
    errorMessage: null,
    gate,
    siteId: snapshot.siteId,
    enrollmentCount: snapshot.enrollments.length,
    items: snapshot.enrollments.map(toItem),
  };
}
