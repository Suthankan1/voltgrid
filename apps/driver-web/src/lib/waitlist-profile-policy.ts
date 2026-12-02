/**
 * DRV-09 waitlist presentation policy.
 * Distinct from reservations; start time is never guaranteed.
 */

import {
  GUARANTEED_START_TIME_MODE,
  MIN_ETA_SAMPLES,
  mayClaimGuaranteedStartTime,
} from "./waitlist-policy";

export type WaitlistStatusGateLike = {
  guaranteedStartTimeMode: string;
  guaranteedStartEnabled: boolean;
  minEtaSamples: number;
  etaAlwaysUncertain: boolean;
};

export type WaitlistEntryLike = {
  id: string;
  organizationId: string;
  driverSubjectId: string;
  stationId: string;
  evseId: number;
  position: number;
  status: string;
  expiresAt: string;
  etaSeconds: number | null;
  etaSampleSize: number;
  etaUncertain: boolean;
  guaranteedStartClaimed: boolean;
};

export type WaitlistGateInterpretation = {
  guaranteedStartTimeMode: typeof GUARANTEED_START_TIME_MODE;
  guaranteedStartEnabled: boolean;
  guaranteedStartClaimed: boolean;
  etaAlwaysUncertain: boolean;
  minEtaSamples: number;
  detail: string;
};

export function interpretWaitlistGateStatus(
  status: WaitlistStatusGateLike | null | undefined,
): WaitlistGateInterpretation {
  const minSamples =
    typeof status?.minEtaSamples === "number" && status.minEtaSamples > 0
      ? status.minEtaSamples
      : MIN_ETA_SAMPLES;
  return {
    guaranteedStartTimeMode: GUARANTEED_START_TIME_MODE,
    guaranteedStartEnabled: false,
    guaranteedStartClaimed: false,
    etaAlwaysUncertain: true,
    minEtaSamples: minSamples,
    detail: `Guaranteed start ${GUARANTEED_START_TIME_MODE}. ETA always uncertain (min samples ${minSamples}). Distinct from reservations.`,
  };
}

export function interpretWaitlistEntries(
  entries: WaitlistEntryLike[] | null | undefined,
): { count: number; detail: string } {
  if (!entries) {
    return { count: 0, detail: "Waitlist unavailable." };
  }
  return {
    count: entries.length,
    detail:
      entries.length === 0
        ? "No active waitlist entries for this EVSE. Start time is never guaranteed."
        : `${entries.length} waitlist entr${entries.length === 1 ? "y" : "ies"}. Guaranteed start stays DISABLED.`,
  };
}

export function waitlistEntryDisplayFlags(entry: WaitlistEntryLike): {
  etaUncertain: boolean;
  guaranteedStartClaimed: boolean;
  etaLabel: string;
} {
  const etaUncertain = true; // fail-closed while guaranteed start DISABLED
  const guaranteedStartClaimed =
    mayClaimGuaranteedStartTime() && entry.guaranteedStartClaimed === true ? false : false;
  const etaLabel =
    entry.etaSeconds == null
      ? "ETA unknown"
      : etaUncertain
        ? `ETA ~${entry.etaSeconds}s (uncertain)`
        : `ETA ${entry.etaSeconds}s`;
  return { etaUncertain, guaranteedStartClaimed, etaLabel };
}
