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
