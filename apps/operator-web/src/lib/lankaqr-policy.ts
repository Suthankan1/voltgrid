/**
 * PAY-03 LANKAQR / ad-hoc QR policy.
 * Live acquirer capture stays disabled.
 */

export type LankaQrCaptureMode = "DISABLED";

export const LANKAQR_CAPTURE_MODE: LankaQrCaptureMode = "DISABLED";

export function mayCallLiveAcquirer(): boolean {
  return LANKAQR_CAPTURE_MODE !== "DISABLED";
}

export function mayCaptureLiveQrPayment(): boolean {
  return false;
}
