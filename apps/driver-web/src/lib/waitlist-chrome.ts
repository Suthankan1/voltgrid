import type { WaitlistSnapshot } from "./waitlist-api";
import { waitlistEntryDisplayFlags } from "./waitlist-profile-policy";

export type WaitlistChromeModel = {
  title: string;
  availability: "live" | "empty" | "unconfigured" | "unavailable";
  gateDetail: string;
  message: string | null;
  guaranteedStartEnabled: boolean;
  guaranteedStartClaimed: boolean;
  etaAlwaysUncertain: boolean;
  targetLabel: string | null;
  emptyTitle: string;
  emptyDescription: string;
  items: Array<{
    id: string;
    stationId: string;
    evseId: number;
    position: number;
    status: string;
    expiresAt: string;
    etaLabel: string;
    etaUncertain: boolean;
    guaranteedStartClaimed: boolean;
  }>;
};

export function buildWaitlistChromeModel(
  snapshot: WaitlistSnapshot | null | undefined,
): WaitlistChromeModel {
  const base = {
    title: "Waitlist",
    guaranteedStartEnabled: false,
    guaranteedStartClaimed: false,
    etaAlwaysUncertain: true,
    emptyTitle: "No waitlist entries",
    emptyDescription:
      "Queue is empty for this EVSE. ETA stays uncertain; start time is never guaranteed.",
  };

  if (!snapshot || snapshot.state === "unavailable") {
    return {
      ...base,
      availability: "unavailable",
      gateDetail: snapshot?.gateInterpretation.detail ?? "Waitlist gates pending.",
      message: snapshot?.message ?? "Waitlist could not be loaded.",
      targetLabel: null,
      items: [],
    };
  }

  const targetLabel = snapshot.target
    ? `${snapshot.target.stationId} · EVSE ${snapshot.target.evseId}`
    : null;

  if (!snapshot.target) {
    return {
      ...base,
      availability: "unconfigured",
      gateDetail: snapshot.gateInterpretation.detail,
      message:
        "Set DRIVER_WAITLIST_STATION_ID and DRIVER_WAITLIST_EVSE_ID to load a station EVSE queue. Gate status still applies.",
      targetLabel: null,
      items: [],
    };
  }

  const items = snapshot.entries.map((entry) => {
    const flags = waitlistEntryDisplayFlags(entry);
    return {
      id: entry.id,
      stationId: entry.stationId,
      evseId: entry.evseId,
      position: entry.position,
      status: entry.status,
      expiresAt: entry.expiresAt,
      etaLabel: flags.etaLabel,
      etaUncertain: flags.etaUncertain,
      guaranteedStartClaimed: flags.guaranteedStartClaimed,
    };
  });

  if (items.length === 0) {
    return {
      ...base,
      availability: "empty",
      gateDetail: `${snapshot.gateInterpretation.detail} ${snapshot.interpretation.detail}`.trim(),
      message: null,
      targetLabel,
      items: [],
    };
  }

  return {
    ...base,
    availability: "live",
    gateDetail: `${snapshot.gateInterpretation.detail} ${snapshot.interpretation.detail}`.trim(),
    message: null,
    targetLabel,
    items,
  };
}
