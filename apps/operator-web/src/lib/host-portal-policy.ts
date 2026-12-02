/**
 * HOST-01 site-host portal policy (read-only operational pilot).
 * Finance/revenue/settlement stay disabled until reconciled release is authorized.
 */

export type HostFinanceViewMode = "DISABLED";
export type HostPortalPilotMode = "READ_ONLY_OPERATIONS";

export const HOST_FINANCE_VIEW_MODE: HostFinanceViewMode = "DISABLED";
export const HOST_PORTAL_PILOT_MODE: HostPortalPilotMode = "READ_ONLY_OPERATIONS";

export function mayShowHostFinanceViews(): boolean {
  return HOST_FINANCE_VIEW_MODE !== "DISABLED";
}

export function mayClaimHostUptimePercent(): boolean {
  // Pilot never invents uptime; freshness must be explicit from observations.
  return false;
}

export function mayExportHostOperationalReport(): boolean {
  return HOST_PORTAL_PILOT_MODE === "READ_ONLY_OPERATIONS";
}

export type HostSiteAssignment = {
  organizationId: string;
  siteId: string;
  userId: string;
  status: "ACTIVE" | "REVOKED";
};

export function filterSitesForHost(
  assignments: HostSiteAssignment[],
  organizationId: string,
  userId: string,
  candidateSiteIds: string[],
): string[] {
  const allowed = new Set(
    assignments
      .filter(
        a =>
          a.status === "ACTIVE" &&
          a.organizationId === organizationId &&
          a.userId === userId,
      )
      .map(a => a.siteId),
  );
  return candidateSiteIds.filter(id => allowed.has(id));
}

export type HostPortalStatusLike = {
  pilotMode: string;
  financeViewMode: string;
  uptimeClaimAllowed: boolean;
  financeViewsEnabled: boolean;
};

export type HostPortalGateInterpretation = {
  pilotMode: string;
  financeViewMode: HostFinanceViewMode;
  uptimeClaimAllowed: boolean;
  financeViewsEnabled: boolean;
  detail: string;
};

/**
 * Fail-closed HOST-01 portal gates for operator UI.
 * GraphQL finance/uptime enablement echoes still render as DISABLED / false.
 */
export function interpretHostPortalStatus(
  status: HostPortalStatusLike | null | undefined,
): HostPortalGateInterpretation {
  if (!status) {
    return {
      pilotMode: HOST_PORTAL_PILOT_MODE,
      financeViewMode: HOST_FINANCE_VIEW_MODE,
      uptimeClaimAllowed: false,
      financeViewsEnabled: false,
      detail:
        "Host portal gates could not be verified — finance views stay DISABLED; uptime percentages are never invented.",
    };
  }

  const financeMode = status.financeViewMode.trim().toUpperCase();
  const suspicious =
    financeMode !== "DISABLED" ||
    status.financeViewsEnabled === true ||
    status.uptimeClaimAllowed === true;

  return {
    pilotMode: status.pilotMode.trim() || HOST_PORTAL_PILOT_MODE,
    financeViewMode: HOST_FINANCE_VIEW_MODE,
    uptimeClaimAllowed: false,
    financeViewsEnabled: false,
    detail: suspicious
      ? "HOST_FINANCE_DISABLED stays in force — finance views and uptime claims remain withheld regardless of GraphQL echoes."
      : "Read-only host pilot. Finance views stay DISABLED; uptime percentages are never invented.",
  };
}
