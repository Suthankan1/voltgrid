import { DriverFeatureGates } from "./driver-feature-gates";

/**
 * DRV-02 discoverSites presentation policy for the driver shell.
 * Never invents coordinates or free capacity; licensed map tiles stay DISABLED.
 */

export const MapProviderMode = {
  DISABLED: "DISABLED",
} as const;

export type DiscoveryAvailability = "AVAILABLE" | "OCCUPIED" | "UNKNOWN" | "STALE" | string;

export type DiscoveredConnectorLike = {
  stationId?: string | null;
  evseId?: number | null;
  connectorId?: number | null;
  status?: string | null;
  statusFreshness?: string | null;
  connectorStandard?: string | null;
  powerType?: string | null;
};

export type DiscoveredSiteLike = {
  siteId: string;
  organizationId?: string | null;
  name: string;
  latitude?: number | null;
  longitude?: number | null;
  accessibilityStatus?: string | null;
  availability?: DiscoveryAvailability | null;
  listAccessible?: boolean | null;
  mapProviderMode?: string | null;
  connectors?: DiscoveredConnectorLike[] | null;
};

export type DiscoveredSitePageLike = {
  content?: DiscoveredSiteLike[] | null;
  page?: number | null;
  size?: number | null;
  totalElements?: number | null;
  hasNext?: boolean | null;
  mapProviderMode?: string | null;
};

export function currentMapProviderMode(): string {
  if (DriverFeatureGates.licensedMapTiles) {
    // Product gate still requires explicit DISABLED until map licensing lands.
    return MapProviderMode.DISABLED;
  }
  return MapProviderMode.DISABLED;
}

export function mayRenderLicensedMapTiles(mode?: string | null): boolean {
  const resolved = (mode ?? currentMapProviderMode()).toUpperCase();
  return (
    DriverFeatureGates.licensedMapTiles &&
    resolved !== MapProviderMode.DISABLED &&
    !resolved.includes("DISABLED")
  );
}

/** STALE/UNKNOWN (and missing) never count as definitive free capacity. */
export function isDefinitiveFreeCapacity(availability?: string | null): boolean {
  if (availability == null || availability.trim() === "") {
    return false;
  }
  const value = availability.toUpperCase();
  if (value === "STALE" || value === "UNKNOWN") {
    return false;
  }
  return value === "AVAILABLE";
}

export function interpretDiscoveredSitePage(page: DiscoveredSitePageLike | null | undefined): {
  sites: DiscoveredSiteLike[];
  mayShowMapTiles: boolean;
  definitiveFreeCount: number;
  detail: string;
} {
  if (!page) {
    return {
      sites: [],
      mayShowMapTiles: false,
      definitiveFreeCount: 0,
      detail: "discovery page missing",
    };
  }

  const pageMode = (page.mapProviderMode ?? "").toUpperCase();
  const suspiciousMap =
    pageMode.includes("ENABLED") ||
    pageMode.includes("LIVE") ||
    (pageMode !== "" && pageMode !== MapProviderMode.DISABLED);

  const sites = Array.isArray(page.content) ? page.content.filter(site => !!site?.siteId) : [];
  let definitiveFreeCount = 0;
  for (const site of sites) {
    if (isDefinitiveFreeCapacity(site.availability)) {
      definitiveFreeCount += 1;
    }
  }

  return {
    sites,
    mayShowMapTiles: mayRenderLicensedMapTiles(page.mapProviderMode) && !suspiciousMap,
    definitiveFreeCount: suspiciousMap ? 0 : definitiveFreeCount,
    detail: suspiciousMap
      ? "map provider claimed enabled while product gate stays DISABLED"
      : "discovery list interpreted fail-closed",
  };
}
