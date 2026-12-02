import type {
  HostPortalSnapshot,
  HostSiteOperationalSnapshot,
} from "./host-portal-api";
import {
  interpretHostPortalStatus,
  mayClaimHostUptimePercent,
  mayShowHostFinanceViews,
  type HostPortalGateInterpretation,
} from "./host-portal-policy";

export type HostPortalAvailability = "live" | "unavailable" | "empty";

export type HostSitePresentation = {
  siteId: string;
  siteName: string;
  stationCount: number;
  onlineStationCount: number;
  freshness: string;
  observedAt: string;
  note: string;
  uptimeClaimAllowedClaim: boolean;
  uptimeClaimAllowedHonest: boolean;
};

export type HostPortalPresentationModel = {
  availability: HostPortalAvailability;
  errorMessage: string | null;
  gate: HostPortalGateInterpretation;
  siteCount: number | null;
  financeViewsHonest: boolean;
  items: HostSitePresentation[];
};

function toItem(site: HostSiteOperationalSnapshot): HostSitePresentation {
  return {
    siteId: site.siteId,
    siteName: site.siteName,
    stationCount: site.stationCount,
    onlineStationCount: site.onlineStationCount,
    freshness: site.freshness,
    observedAt: site.observedAt ?? "—",
    note: site.note ?? "—",
    uptimeClaimAllowedClaim: site.uptimeClaimAllowed,
    uptimeClaimAllowedHonest:
      mayClaimHostUptimePercent() && site.uptimeClaimAllowed,
  };
}

/**
 * Builds HOST-01 presentation without inventing finance views or uptime %.
 */
export function buildHostPortalModel(
  snapshot: HostPortalSnapshot,
): HostPortalPresentationModel {
  if (snapshot.state === "unavailable") {
    return {
      availability: "unavailable",
      errorMessage: snapshot.message,
      gate: interpretHostPortalStatus(null),
      siteCount: null,
      financeViewsHonest: mayShowHostFinanceViews(),
      items: [],
    };
  }

  const gate = interpretHostPortalStatus(snapshot.status);
  if (snapshot.sites.length === 0) {
    return {
      availability: "empty",
      errorMessage: null,
      gate,
      siteCount: 0,
      financeViewsHonest: mayShowHostFinanceViews(),
      items: [],
    };
  }

  return {
    availability: "live",
    errorMessage: null,
    gate,
    siteCount: snapshot.sites.length,
    financeViewsHonest: mayShowHostFinanceViews(),
    items: snapshot.sites.map(toItem),
  };
}
