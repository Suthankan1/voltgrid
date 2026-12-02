/**
 * DRV-07 route planner policy.
 * Licensed routing provider stays disabled; never guarantee SoC or availability.
 */

export type LicensedRoutingProviderMode = "DISABLED";

export const LICENSED_ROUTING_PROVIDER_MODE: LicensedRoutingProviderMode = "DISABLED";

export function mayCallLiveRoutingProvider(): boolean {
  return LICENSED_ROUTING_PROVIDER_MODE !== "DISABLED";
}

export function mayClaimGuaranteedArrivalSoc(): boolean {
  return false;
}

export function mayClaimGuaranteedChargerAvailability(): boolean {
  return false;
}

export type RoutePlannerStatusLike = {
  licensedRoutingProviderMode: string;
  liveProviderAllowed: boolean;
  syntheticPlansAllowed: boolean;
  arrivalSocGuaranteed: boolean;
  chargerAvailabilityGuaranteed: boolean;
};

export type RoutePlanStopLike = {
  id: string;
  sequenceNo: number;
  stationId: string | null;
  stopLat: string;
  stopLon: string;
  freshnessStatus: string;
  estimatedStopMinutes: number | null;
};

export type RoutePlanLike = {
  id: string;
  organizationId: string;
  driverSubjectId: string;
  originLat: string;
  originLon: string;
  destLat: string;
  destLon: string;
  vehicleId: string | null;
  connectorType: string | null;
  locationConsent: boolean;
  status: string;
  uncertaintyNote: string;
  stops: RoutePlanStopLike[];
  arrivalSocGuaranteed: boolean;
  chargerAvailabilityGuaranteed: boolean;
  createdAt: string;
};

export type RoutePlannerGateInterpretation = {
  providerMode: LicensedRoutingProviderMode;
  liveProviderAllowed: boolean;
  syntheticPlansAllowed: boolean;
  arrivalSocGuaranteed: boolean;
  chargerAvailabilityGuaranteed: boolean;
  detail: string;
};

export type RoutePlanInterpretation = {
  status: string;
  arrivalSocClaim: boolean;
  chargerAvailabilityClaim: boolean;
  liveProviderClaim: boolean;
  detail: string;
};

export function interpretRoutePlannerStatus(
  status: RoutePlannerStatusLike | null | undefined,
): RoutePlannerGateInterpretation {
  return {
    providerMode: LICENSED_ROUTING_PROVIDER_MODE,
    liveProviderAllowed: false,
    syntheticPlansAllowed: status?.syntheticPlansAllowed === true,
    arrivalSocGuaranteed: false,
    chargerAvailabilityGuaranteed: false,
    detail:
      "Licensed routing provider DISABLED. Arrival SoC and charger availability stay unguaranteed.",
  };
}

export function interpretRoutePlan(plan: RoutePlanLike | null | undefined): RoutePlanInterpretation {
  if (!plan) {
    return {
      status: "MISSING",
      arrivalSocClaim: false,
      chargerAvailabilityClaim: false,
      liveProviderClaim: false,
      detail: "No route plan loaded.",
    };
  }

  // Fail-closed even if GraphQL echoes true guarantee flags or ENABLED provider copy.
  const suspiciousLive =
    plan.arrivalSocGuaranteed === true ||
    plan.chargerAvailabilityGuaranteed === true ||
    /ENABLED|LIVE|GUARANTEED/i.test(plan.uncertaintyNote);

  return {
    status: plan.status,
    arrivalSocClaim: mayClaimGuaranteedArrivalSoc() && plan.arrivalSocGuaranteed ? false : false,
    chargerAvailabilityClaim:
      mayClaimGuaranteedChargerAvailability() && plan.chargerAvailabilityGuaranteed
        ? false
        : false,
    liveProviderClaim: false,
    detail: suspiciousLive
      ? `Plan ${plan.status} kept fail-closed; refuse live/guarantee claims.`
      : `Plan ${plan.status}. Synthetic/provider-disabled path only; no SoC or availability guarantee.`,
  };
}
