import type { SmartChargingSchedule, SmartChargingSnapshot } from "./smart-charging-api";
import {
  ampsWithinSiteLimit,
  interpretSmartChargingStatus,
  mayClaimReadinessGuarantee,
  type SmartChargingGateInterpretation,
} from "./smart-charging-policy";

export type SmartChargingAvailability = "live" | "unavailable" | "empty" | "needs-site";

export type SmartChargingSchedulePresentation = {
  id: string;
  status: string;
  stationLabel: string;
  departureAt: string;
  energyLabel: string;
  ampsLabel: string;
  withinLimit: boolean;
  feasibilityNote: string;
  readinessGuaranteedClaim: boolean;
  readinessGuaranteedHonest: boolean;
  createdAt: string;
};

export type SmartChargingPresentationModel = {
  availability: SmartChargingAvailability;
  errorMessage: string | null;
  gate: SmartChargingGateInterpretation;
  siteId: string | null;
  scheduleCount: number | null;
  items: SmartChargingSchedulePresentation[];
};

function toItem(schedule: SmartChargingSchedule): SmartChargingSchedulePresentation {
  return {
    id: schedule.id,
    status: schedule.status,
    stationLabel: `${schedule.stationId} · EVSE ${schedule.evseId}`,
    departureAt: schedule.departureAt,
    energyLabel: `${schedule.energyNeedWh} Wh`,
    ampsLabel: `${schedule.plannedAmps} A / limit ${schedule.siteLimitAmps} A`,
    withinLimit: ampsWithinSiteLimit(schedule.plannedAmps, schedule.siteLimitAmps),
    feasibilityNote: schedule.feasibilityNote,
    readinessGuaranteedClaim: schedule.readinessGuaranteed,
    readinessGuaranteedHonest: mayClaimReadinessGuarantee() && schedule.readinessGuaranteed,
    createdAt: schedule.createdAt,
  };
}

/**
 * Builds ENR-02 smart charging presentation without inventing live dispatch
 * or readiness guarantees.
 */
export function buildSmartChargingModel(
  snapshot: SmartChargingSnapshot,
): SmartChargingPresentationModel {
  if (snapshot.state === "unavailable") {
    return {
      availability: "unavailable",
      errorMessage: snapshot.message,
      gate: interpretSmartChargingStatus(null),
      siteId: null,
      scheduleCount: null,
      items: [],
    };
  }

  const gate = interpretSmartChargingStatus(snapshot.status);
  if (!snapshot.siteId) {
    return {
      availability: "needs-site",
      errorMessage: null,
      gate,
      siteId: null,
      scheduleCount: null,
      items: [],
    };
  }

  if (snapshot.schedules.length === 0) {
    return {
      availability: "empty",
      errorMessage: null,
      gate,
      siteId: snapshot.siteId,
      scheduleCount: 0,
      items: [],
    };
  }

  return {
    availability: "live",
    errorMessage: null,
    gate,
    siteId: snapshot.siteId,
    scheduleCount: snapshot.schedules.length,
    items: snapshot.schedules.map(toItem),
  };
}
