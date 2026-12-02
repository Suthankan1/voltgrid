import type { ReservationsSnapshot } from "./reservation-api";
import { reservationDisplayFlags } from "./reservation-profile-policy";

export type ReservationChromeModel = {
  title: string;
  availability: "live" | "empty" | "unavailable";
  gateDetail: string;
  message: string | null;
  chargerConfirmedEnabled: boolean;
  paymentCaptureEnabled: boolean;
  emptyTitle: string;
  emptyDescription: string;
  items: Array<{
    id: string;
    stationId: string;
    evseId: number;
    status: string;
    windowLabel: string;
    expiresAt: string;
    feeDisclosure: string;
    chargerConfirmedClaim: boolean;
    capabilityOk: boolean;
  }>;
};

export function buildReservationChromeModel(
  snapshot: ReservationsSnapshot | null | undefined,
): ReservationChromeModel {
  const base = {
    title: "Reservations",
    chargerConfirmedEnabled: false,
    paymentCaptureEnabled: false,
    emptyTitle: "No reservations yet",
    emptyDescription:
      "Local holds appear here after booking. REQUESTED/PENDING never mean the charger confirmed the window.",
  };

  if (!snapshot || snapshot.state === "unavailable") {
    return {
      ...base,
      availability: "unavailable",
      gateDetail: snapshot?.gateInterpretation.detail ?? "Reservation gates pending.",
      message: snapshot?.message ?? "Reservations could not be loaded.",
      items: [],
    };
  }

  const items = snapshot.reservations.map((row) => {
    const flags = reservationDisplayFlags(row);
    return {
      id: row.id,
      stationId: row.stationId,
      evseId: row.evseId,
      status: flags.status,
      windowLabel: `${row.windowStart} → ${row.windowEnd}`,
      expiresAt: row.expiresAt,
      feeDisclosure: row.feeDisclosure || snapshot.gateInterpretation.feeDisclosure,
      chargerConfirmedClaim: flags.chargerConfirmedClaim,
      capabilityOk: row.capabilityOk,
    };
  });

  if (items.length === 0) {
    return {
      ...base,
      availability: "empty",
      gateDetail: `${snapshot.gateInterpretation.detail} ${snapshot.interpretation.detail}`.trim(),
      message: null,
      items: [],
    };
  }

  return {
    ...base,
    availability: "live",
    gateDetail: `${snapshot.gateInterpretation.detail} ${snapshot.interpretation.detail}`.trim(),
    message: null,
    items,
  };
}
