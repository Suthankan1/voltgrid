/**
 * AUTH-01 RFID / authorization-token policy for operator chrome.
 * Live charger authorize and CommercialActivationGate stay DISABLED.
 */

export type RfidLiveAuthorizeMode = "DISABLED";

export const RFID_LIVE_AUTHORIZE_MODE: RfidLiveAuthorizeMode = "DISABLED";

export type RfidTokenGateLike = {
  liveChargerAuthorizeEnabled: boolean;
  commercialActivationWired: boolean;
  physicalReaderAcceptanceEnabled: boolean;
};

export type RfidTokenGateInterpretation = {
  liveAuthorizeMode: RfidLiveAuthorizeMode;
  liveChargerAuthorizeEnabled: boolean;
  commercialActivationWired: boolean;
  physicalReaderAcceptanceEnabled: boolean;
  detail: string;
};

export const DISABLED_RFID_TOKEN_GATE: RfidTokenGateLike = {
  liveChargerAuthorizeEnabled: false,
  commercialActivationWired: false,
  physicalReaderAcceptanceEnabled: false,
};

export function mayAuthorizeOnLiveCharger(): boolean {
  return false;
}

export function mayWireCommercialActivation(): boolean {
  return false;
}

/**
 * Fail-closed AUTH-01 gates for operator UI.
 * GraphQL / payload true echoes still render as DISABLED / false.
 */
export function interpretRfidTokenGate(
  gate: RfidTokenGateLike | null | undefined,
): RfidTokenGateInterpretation {
  if (!gate) {
    return {
      liveAuthorizeMode: RFID_LIVE_AUTHORIZE_MODE,
      liveChargerAuthorizeEnabled: false,
      commercialActivationWired: false,
      physicalReaderAcceptanceEnabled: false,
      detail:
        "RFID token gates could not be verified — live charger authorize, physical reader acceptance, and CommercialActivationGate stay DISABLED.",
    };
  }

  const suspicious =
    gate.liveChargerAuthorizeEnabled === true ||
    gate.commercialActivationWired === true ||
    gate.physicalReaderAcceptanceEnabled === true;

  return {
    liveAuthorizeMode: RFID_LIVE_AUTHORIZE_MODE,
    liveChargerAuthorizeEnabled: false,
    commercialActivationWired: false,
    physicalReaderAcceptanceEnabled: false,
    detail: suspicious
      ? "RFID token gates stay fail-closed — live charger authorize, physical reader acceptance, and CommercialActivationGate stay DISABLED regardless of echoes."
      : "Fingerprint-only inventory. Live charger authorize, physical reader acceptance, and CommercialActivationGate stay DISABLED.",
  };
}

/** Inventory must never present a raw RFID value — suffixes only. */
export function isSuffixOnlyInventoryValue(value: string | null | undefined): boolean {
  if (typeof value !== "string" || value.trim() === "") {
    return true;
  }
  // Raw tokens are longer opaque strings; suffixes are short trailing masks.
  return value.trim().length <= 8 && !value.includes(" ");
}
