/**
 * DRV-08 reservation policy.
 * Local REQUESTED/PENDING is not a charger-confirmed guarantee.
 */

export type ChargerConfirmedReservationMode = "DISABLED";
export type ReservationStatus =
  | "REQUESTED"
  | "PENDING"
  | "CONFIRMED"
  | "REJECTED"
  | "EXPIRED"
  | "CANCELED"
  | "NO_SHOW"
  | "UNCERTAIN";

export const CHARGER_CONFIRMED_RESERVATION_MODE: ChargerConfirmedReservationMode = "DISABLED";

export function mayClaimChargerConfirmedHold(status: ReservationStatus): boolean {
  if (CHARGER_CONFIRMED_RESERVATION_MODE === "DISABLED") return false;
  return status === "CONFIRMED";
}

export function feeDisclosureCopy(): string {
  return "Hold/no-show fees disclosed at booking; payment capture DISABLED in this foundation.";
}
