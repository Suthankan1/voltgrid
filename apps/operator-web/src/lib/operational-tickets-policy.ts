import type {
  OperationalTicket,
  OperationalTicketPartnerMode,
} from "./operational-tickets-api";

export type PartnerGateInterpretation = {
  partnerBridgeAllowed: boolean;
  observabilityAutoIntakeAllowed: boolean;
  partnerModeLabel: string;
  detail: string;
};

/**
 * Fail-closed partner / auto-intake interpretation for OPS-02 triage UI.
 * GraphQL claims of ENABLED still render as DISABLED in the console.
 */
export function interpretOperationalTicketPartnerMode(
  mode: OperationalTicketPartnerMode | null | undefined,
): PartnerGateInterpretation {
  if (!mode) {
    return {
      partnerBridgeAllowed: false,
      observabilityAutoIntakeAllowed: false,
      partnerModeLabel: "DISABLED",
      detail:
        "Partner integration mode could not be verified — bridge and auto-intake stay DISABLED.",
    };
  }

  const reported = mode.partnerIntegrationMode.trim().toUpperCase();
  const honestDisabled = reported === "DISABLED";
  const partnerBridgeAllowed = false;
  const observabilityAutoIntakeAllowed = false;

  if (
    !honestDisabled ||
    mode.partnerBridgeEnabled ||
    mode.observabilityAutoIntakeEnabled
  ) {
    return {
      partnerBridgeAllowed,
      observabilityAutoIntakeAllowed,
      partnerModeLabel: "DISABLED",
      detail:
        "PartnerIntegrationMode stays DISABLED — bridge, OCPI, and observability auto-intake remain withheld regardless of GraphQL claims.",
    };
  }

  return {
    partnerBridgeAllowed,
    observabilityAutoIntakeAllowed,
    partnerModeLabel: "DISABLED",
    detail:
      "PartnerIntegrationMode is DISABLED. Manual operator intake only; no partner bridge or Alertmanager auto-tickets.",
  };
}

/** Tickets that claim partner ENABLED modes are still listed but never labeled as partner-live. */
export function ticketPartnerClaimIsHonest(ticket: OperationalTicket): boolean {
  return ticket.partnerIntegrationMode.trim().toUpperCase() === "DISABLED";
}
