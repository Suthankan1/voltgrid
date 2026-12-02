/**
 * DRV-08 reservation list presentation policy.
 * Local REQUESTED/PENDING is never a charger-confirmed guarantee.
 */

import {
  CHARGER_CONFIRMED_RESERVATION_MODE,
  feeDisclosureCopy,
  mayClaimChargerConfirmedHold,
  type ReservationStatus,
} from "./reservation-policy";

export type ReservationGateStatusLike = {
  chargerConfirmedMode: string;
  chargerConfirmedEnabled: boolean;
  paymentCaptureEnabled: boolean;
  defaultFeeDisclosure: string;
};

export type ReservationLike = {
  id: string;
  organizationId: string;
  driverSubjectId: string;
  stationId: string;
  evseId: number;
  status: string;
  windowStart: string;
  windowEnd: string;
  expiresAt: string;
  feeDisclosure: string;
  cancellationReason: string | null;
  capabilityOk: boolean;
  chargerConfirmed: boolean;
};

export type ReservationGateInterpretation = {
  chargerConfirmedMode: typeof CHARGER_CONFIRMED_RESERVATION_MODE;
  chargerConfirmedEnabled: boolean;
  paymentCaptureEnabled: boolean;
  feeDisclosure: string;
  detail: string;
};

export type ReservationsInterpretation = {
  count: number;
  detail: string;
};

const KNOWN_STATUSES = new Set([
  "REQUESTED",
  "PENDING",
  "CONFIRMED",
  "REJECTED",
  "EXPIRED",
  "CANCELED",
  "NO_SHOW",
  "UNCERTAIN",
]);

export function normalizeReservationStatus(status: string): ReservationStatus {
  const upper = status.trim().toUpperCase();
  if (KNOWN_STATUSES.has(upper)) return upper as ReservationStatus;
  return "UNCERTAIN";
}

export function interpretReservationGateStatus(
  status: ReservationGateStatusLike | null | undefined,
): ReservationGateInterpretation {
  const fee = status?.defaultFeeDisclosure?.trim() || feeDisclosureCopy();
  return {
    chargerConfirmedMode: CHARGER_CONFIRMED_RESERVATION_MODE,
    chargerConfirmedEnabled: false,
    paymentCaptureEnabled: false,
    feeDisclosure: fee,
    detail: `Charger-confirmed mode ${CHARGER_CONFIRMED_RESERVATION_MODE}. Payment capture DISABLED. ${fee}`,
  };
}

export function interpretDriverReservations(
  reservations: ReservationLike[] | null | undefined,
): ReservationsInterpretation {
  if (!reservations) {
    return { count: 0, detail: "Reservation list unavailable." };
  }
  return {
    count: reservations.length,
    detail:
      reservations.length === 0
        ? "No local holds. REQUESTED/PENDING never imply charger confirmation."
        : `${reservations.length} local reservation${reservations.length === 1 ? "" : "s"}. Charger-confirmed claims stay DISABLED.`,
  };
}

export function reservationDisplayFlags(row: ReservationLike): {
  status: ReservationStatus;
  chargerConfirmedClaim: boolean;
  paymentCaptureClaim: boolean;
} {
  const status = normalizeReservationStatus(row.status);
  return {
    status,
    // Fail-closed even if GraphQL echoes chargerConfirmed=true.
    chargerConfirmedClaim: mayClaimChargerConfirmedHold(status) && row.chargerConfirmed === true
      ? false
      : false,
    paymentCaptureClaim: false,
  };
}
