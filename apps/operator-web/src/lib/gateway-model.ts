import type { GatewaySnapshot } from "./gateway-api";
import {
  COMPLIANT_PAYMENT_OPTIONS,
  interpretGatewayStatus,
  mayCaptureLiveGatewayPayment,
  mayStoreRawCardData,
  type GatewayGateInterpretation,
  type GatewayPaymentOption,
} from "./gateway-policy";

export type GatewayAvailability = "live" | "unavailable";

export type GatewayPresentationModel = {
  availability: GatewayAvailability;
  errorMessage: string | null;
  gate: GatewayGateInterpretation;
  paymentOptions: readonly GatewayPaymentOption[];
  liveCaptureHonest: boolean;
  panCvvHonest: boolean;
};

/**
 * Builds PAY-02 presentation without enabling live capture or PAN/CVV.
 */
export function buildGatewayModel(snapshot: GatewaySnapshot): GatewayPresentationModel {
  if (snapshot.state === "unavailable") {
    return {
      availability: "unavailable",
      errorMessage: snapshot.message,
      gate: interpretGatewayStatus(null),
      paymentOptions: COMPLIANT_PAYMENT_OPTIONS,
      liveCaptureHonest: false,
      panCvvHonest: false,
    };
  }

  const gate = interpretGatewayStatus(snapshot.status);
  return {
    availability: "live",
    errorMessage: null,
    gate,
    paymentOptions: gate.compliantPaymentOptions,
    liveCaptureHonest: mayCaptureLiveGatewayPayment() && snapshot.status.liveCaptureAllowed,
    panCvvHonest: mayStoreRawCardData() && snapshot.status.panCvvAccepted,
  };
}
