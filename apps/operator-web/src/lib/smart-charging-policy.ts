/**
 * ENR-02 smart charging policy.
 * Live dispatch stays disabled; readiness is never guaranteed.
 */

export type SmartChargingDispatchMode = "DISABLED";

export const SMART_CHARGING_DISPATCH_MODE: SmartChargingDispatchMode = "DISABLED";

export function mayDispatchLiveSmartChargingProfile(): boolean {
  return SMART_CHARGING_DISPATCH_MODE !== "DISABLED";
}

export function mayClaimReadinessGuarantee(): boolean {
  return false;
}

export function ampsWithinSiteLimit(plannedAmps: number, siteLimitAmps: number): boolean {
  return plannedAmps > 0 && plannedAmps <= siteLimitAmps;
}

export type SmartChargingStatusLike = {
  dispatchMode: string;
  liveProfileDispatchAllowed: boolean;
  schedulePlanningAllowed: boolean;
  readinessGuaranteeAllowed: boolean;
};

export type SmartChargingGateInterpretation = {
  dispatchMode: SmartChargingDispatchMode;
  liveProfileDispatchAllowed: boolean;
  schedulePlanningAllowed: boolean;
  readinessGuaranteeAllowed: boolean;
  detail: string;
};

/**
 * Fail-closed ENR-02 dispatch/readiness gates for operator UI.
 * GraphQL ENABLED / guaranteed echoes still render as DISABLED / false.
 */
export function interpretSmartChargingStatus(
  status: SmartChargingStatusLike | null | undefined,
): SmartChargingGateInterpretation {
  if (!status) {
    return {
      dispatchMode: SMART_CHARGING_DISPATCH_MODE,
      liveProfileDispatchAllowed: false,
      schedulePlanningAllowed: false,
      readinessGuaranteeAllowed: false,
      detail:
        "Smart charging gates could not be verified — live SetChargingProfile dispatch stays DISABLED; readiness stays unguaranteed.",
    };
  }

  const reported = status.dispatchMode.trim().toUpperCase();
  const suspicious =
    reported !== "DISABLED" ||
    status.liveProfileDispatchAllowed === true ||
    status.readinessGuaranteeAllowed === true;

  return {
    dispatchMode: SMART_CHARGING_DISPATCH_MODE,
    liveProfileDispatchAllowed: false,
    schedulePlanningAllowed: status.schedulePlanningAllowed === true,
    readinessGuaranteeAllowed: false,
    detail: suspicious
      ? "SmartChargingDispatchMode stays DISABLED — live profile dispatch and readiness guarantees remain withheld regardless of GraphQL echoes."
      : "SmartChargingDispatchMode is DISABLED. Schedule planning may proceed; live SetChargingProfile dispatch and readiness guarantees stay withheld.",
  };
}
