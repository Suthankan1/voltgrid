/**
 * INT-03 partner API / webhook policy.
 * Live partner traffic and webhook delivery stay disabled.
 */

export type PartnerApiActivationMode = "DISABLED";

export const PARTNER_API_ACTIVATION_MODE: PartnerApiActivationMode = "DISABLED";

export function mayAuthorizeLivePartnerTraffic(): boolean {
  return PARTNER_API_ACTIVATION_MODE !== "DISABLED";
}

export function mayDeliverLiveWebhooks(): boolean {
  return false;
}

export function withinQuota(requestsInWindow: number, quotaPerMinute: number): boolean {
  return requestsInWindow >= 0 && requestsInWindow <= quotaPerMinute;
}

export function isAllowedSandboxScope(scope: string): boolean {
  return (
    scope === "locations:read" ||
    scope === "sessions:read" ||
    scope === "tariffs:read" ||
    scope === "webhooks:manage"
  );
}

export type PartnerApiStatusLike = {
  activationMode: string;
  livePartnerTrafficAllowed: boolean;
  sandboxRegistrationAllowed: boolean;
  maxQuotaPerMinute: number;
  allowedScopes: string[];
  allowedEvents: string[];
};

export type PartnerApiGateInterpretation = {
  livePartnerTrafficAllowed: boolean;
  liveWebhookDeliveryAllowed: boolean;
  sandboxRegistrationAllowed: boolean;
  activationModeLabel: PartnerApiActivationMode;
  maxQuotaPerMinute: number | null;
  detail: string;
};

/**
 * Fail-closed INT-03 gate interpretation for operator UI.
 * GraphQL ENABLED claims still render as DISABLED.
 */
export function interpretPartnerApiStatus(
  status: PartnerApiStatusLike | null | undefined,
): PartnerApiGateInterpretation {
  if (!status) {
    return {
      livePartnerTrafficAllowed: false,
      liveWebhookDeliveryAllowed: false,
      sandboxRegistrationAllowed: false,
      activationModeLabel: PARTNER_API_ACTIVATION_MODE,
      maxQuotaPerMinute: null,
      detail:
        "Partner API gates could not be verified — live partner traffic and webhook delivery stay DISABLED.",
    };
  }

  const reported = status.activationMode.trim().toUpperCase();
  const honest = reported === "DISABLED" && status.livePartnerTrafficAllowed === false;

  return {
    livePartnerTrafficAllowed: false,
    liveWebhookDeliveryAllowed: false,
    sandboxRegistrationAllowed: status.sandboxRegistrationAllowed === true,
    activationModeLabel: PARTNER_API_ACTIVATION_MODE,
    maxQuotaPerMinute: Number.isFinite(status.maxQuotaPerMinute)
      ? status.maxQuotaPerMinute
      : null,
    detail: honest
      ? `PartnerApiActivationMode is DISABLED (max quota ${status.maxQuotaPerMinute}/min). Sandbox registration ${
          status.sandboxRegistrationAllowed ? "allowed" : "blocked"
        }; live traffic and webhook delivery stay withheld.`
      : "PartnerApiActivationMode stays DISABLED regardless of GraphQL claims — live partner traffic and webhook delivery withheld.",
  };
}
