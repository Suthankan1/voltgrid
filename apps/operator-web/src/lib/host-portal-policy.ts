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
  candidateSiteIds: string[]
): string[] {
  const allowed = new Set(
    assignments
      .filter(
        (a) =>
          a.status === "ACTIVE" &&
          a.organizationId === organizationId &&
          a.userId === userId
      )
      .map((a) => a.siteId)
  );
  return candidateSiteIds.filter((id) => allowed.has(id));
}
