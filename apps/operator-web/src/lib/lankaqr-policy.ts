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

export type LankaQrStatusLike = {
  captureMode: string;
  liveCaptureAllowed: boolean;
  sandboxIntentsAllowed: boolean;
};

export type LankaQrGateInterpretation = {
  captureMode: LankaQrCaptureMode;
  liveCaptureAllowed: boolean;
  sandboxIntentsAllowed: boolean;
  detail: string;
};

/**
 * Fail-closed PAY-03 capture gates for operator UI.
 * GraphQL ENABLED / capture-allowed echoes still render as DISABLED / false.
 */
export function interpretLankaQrStatus(
  status: LankaQrStatusLike | null | undefined,
): LankaQrGateInterpretation {
  if (!status) {
    return {
      captureMode: LANKAQR_CAPTURE_MODE,
      liveCaptureAllowed: false,
      sandboxIntentsAllowed: false,
      detail:
        "LANKAQR gates could not be verified — live acquirer capture stays DISABLED.",
    };
  }

  const reported = status.captureMode.trim().toUpperCase();
  const suspicious = reported !== "DISABLED" || status.liveCaptureAllowed === true;

  return {
    captureMode: LANKAQR_CAPTURE_MODE,
    liveCaptureAllowed: false,
    sandboxIntentsAllowed: status.sandboxIntentsAllowed === true,
    detail: suspicious
      ? "LankaQrCaptureMode stays DISABLED — live acquirer capture remains withheld regardless of GraphQL echoes."
      : "LankaQrCaptureMode is DISABLED. Sandbox intents may proceed; live acquirer capture stays withheld.",
  };
}
