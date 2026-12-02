import type { LankaQrSnapshot } from "./lankaqr-api";
import {
  interpretLankaQrStatus,
  mayCaptureLiveQrPayment,
  type LankaQrGateInterpretation,
} from "./lankaqr-policy";

export type LankaQrAvailability = "live" | "unavailable";

export type LankaQrPresentationModel = {
  availability: LankaQrAvailability;
  errorMessage: string | null;
  gate: LankaQrGateInterpretation;
  liveCaptureHonest: boolean;
};

/**
 * Builds PAY-03 presentation without enabling live acquirer capture.
 */
export function buildLankaQrModel(snapshot: LankaQrSnapshot): LankaQrPresentationModel {
  if (snapshot.state === "unavailable") {
    return {
      availability: "unavailable",
      errorMessage: snapshot.message,
      gate: interpretLankaQrStatus(null),
      liveCaptureHonest: false,
    };
  }

  const gate = interpretLankaQrStatus(snapshot.status);
  return {
    availability: "live",
    errorMessage: null,
    gate,
    liveCaptureHonest: mayCaptureLiveQrPayment() && snapshot.status.liveCaptureAllowed,
  };
}
