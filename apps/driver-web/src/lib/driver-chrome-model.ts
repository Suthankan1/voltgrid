import type { DiscoverSitesSnapshot } from "./discovery-api";
import { isDefinitiveFreeCapacity, type DiscoveredConnectorLike } from "./discovery-list-policy";
import type { DriverHistorySnapshot } from "./driver-history-api";
import { mayExportHistory } from "./driver-history-policy";
import type { DriverShellStatusSnapshot } from "./driver-shell-status-policy";
import type { DriverVehiclesSnapshot } from "./driver-vehicle-api";
import type { LiveSessionSnapshot } from "./live-session-api";
import { mayShowPaymentSuccess } from "./live-session-policy";
import { primaryNavItems, type DriverNavItem } from "./driver-routes";
import { DriverFeatureGates } from "./driver-feature-gates";
import { VEHICLE_CATALOGUE_MODE } from "./vehicle-compatibility-policy";

export type DriverChromeNavItem = {
  id: DriverNavItem["id"];
  href: string;
  label: string;
};

const NAV_LABELS: Record<string, string> = {
  "nav.discover": "Discover",
  "nav.qr": "QR",
  "nav.session": "Session",
  "nav.history": "History",
  "nav.reservations": "Reservations",
  "nav.route": "Route",
  "nav.accessibility": "Accessibility",
  "nav.language": "Language",
  "nav.waitlist": "Waitlist",
  "nav.micromobility": "Micromobility",
  "nav.support": "Support",
  "nav.payment": "Payment",
  "nav.vehicles": "Vehicles",
  "nav.charger": "Charger",
  "nav.quote": "Quote",
  "nav.signIn": "Sign in",
};

export function driverPrimaryChromeNav(): DriverChromeNavItem[] {
  return primaryNavItems().map((item) => ({
    id: item.id,
    href: item.path.includes("[") ? item.path.split("/[")[0] || item.path : item.path,
    label: NAV_LABELS[item.labelKey] ?? item.id,
  }));
}

export type DiscoverChromeModel = {
  title: string;
  gateDetail: string;
  mapTilesAllowed: boolean;
  liveRemoteAllowed: boolean;
  availability: "live" | "empty" | "unavailable";
  message: string | null;
  definitiveFreeCount: number;
  emptyTitle: string;
  emptyDescription: string;
  items: Array<{
    siteId: string;
    name: string;
    availability: string;
    definitiveFree: boolean;
    accessibilityStatus: string;
    connectorCount: number;
    connectors: DiscoveredConnectorLike[];
    latitude: number | null;
    longitude: number | null;
  }>;
};

export function buildDiscoverChromeModel(
  shell: DriverShellStatusSnapshot,
  discovery?: DiscoverSitesSnapshot | null,
): DiscoverChromeModel {
  const base = {
    title: "Discover",
    gateDetail: `${shell.detail} ${discovery?.interpretation.detail ?? "discovery pending"}`.trim(),
    mapTilesAllowed: false,
    liveRemoteAllowed: false,
  };

  if (!discovery || discovery.state === "unavailable") {
    return {
      ...base,
      availability: "unavailable",
      message: discovery?.message ?? "Discovery list could not be loaded.",
      definitiveFreeCount: 0,
      emptyTitle: "Discovery unavailable",
      emptyDescription:
        "List discovery requires Station GraphQL discoverSites. Licensed map tiles stay DISABLED.",
      items: [],
    };
  }

  const interpreted = discovery.interpretation;
  const items = interpreted.sites.map((site) => ({
    siteId: site.siteId,
    name: site.name,
    availability: discovery.mapProviderMode.toUpperCase() === "DISABLED" ? site.availability ?? "UNKNOWN" : "UNKNOWN",
    definitiveFree: interpreted.definitiveFreeCount > 0 && isDefinitiveFreeCapacity(site.availability),
    accessibilityStatus: site.accessibilityStatus ?? "UNKNOWN",
    connectorCount: Array.isArray(site.connectors) ? site.connectors.length : 0,
    connectors: site.connectors ?? [],
    latitude: typeof site.latitude === "number" ? site.latitude : null,
    longitude: typeof site.longitude === "number" ? site.longitude : null,
  }));

  if (items.length === 0) {
    return {
      ...base,
      availability: "empty",
      message: null,
      definitiveFreeCount: 0,
      mapTilesAllowed: interpreted.mayShowMapTiles,
      emptyTitle: "No sites in viewport",
      emptyDescription:
        "Station Service returned an empty discoverSites page for this organization viewport. STALE/UNKNOWN never count as definitive free capacity; map tiles stay DISABLED.",
      items: [],
    };
  }

  return {
    ...base,
    availability: "live",
    message: null,
    definitiveFreeCount: interpreted.definitiveFreeCount,
    mapTilesAllowed: interpreted.mayShowMapTiles,
    emptyTitle: "Sites",
    emptyDescription: "",
    items,
  };
}

export type HistoryChromeItem = {
  organizationId: string;
  stationId: string;
  transactionId: string;
  supportReference: string;
  lifecycleStatus: string;
  paymentLabel: string;
  startedAt: string | null;
  receiptId: string | null;
  receiptNumber: string | null;
  missingReceipt: boolean;
  canDownloadReceipt: boolean;
  downloadWithholdReason: string | null;
};

export type HistoryChromeModel = {
  title: string;
  availability: "live" | "empty" | "unavailable";
  message: string | null;
  exportAllowed: boolean;
  gateDetail: string;
  items: HistoryChromeItem[];
};

export function buildHistoryChromeModel(
  snapshot: DriverHistorySnapshot,
): HistoryChromeModel {
  if (snapshot.state === "unavailable") {
    return {
      title: "History",
      availability: "unavailable",
      message: snapshot.message,
      exportAllowed: false,
      gateDetail: snapshot.interpretation.detail,
      items: [],
    };
  }

  if (snapshot.items.length === 0) {
    return {
      title: "History",
      availability: "empty",
      message: null,
      exportAllowed: false,
      gateDetail: snapshot.interpretation.detail,
      items: [],
    };
  }

  return {
    title: "History",
    availability: "live",
    message: null,
    exportAllowed: mayExportHistory() || snapshot.interpretation.mayExport,
    gateDetail: snapshot.interpretation.detail,
    items: snapshot.items.map((item) => {
      const missing = item.receipt.missingReceipt || !item.receipt.receiptId;
      const refusesPaidClaim =
        item.receipt.paidInvoiceClaim === true ||
        DriverFeatureGates.licensedPaymentCapture;
      return {
        organizationId: item.organizationId,
        stationId: item.stationId,
        transactionId: item.transactionId,
        supportReference: item.supportReference,
        lifecycleStatus: item.lifecycleStatus,
        paymentLabel: item.receipt.missingReceipt
          ? "Receipt missing"
          : item.receipt.paidInvoiceClaim || item.receipt.paymentStatus === "SETTLED"
            ? DriverFeatureGates.licensedPaymentCapture
              ? `Payment ${item.receipt.paymentStatus ?? "unknown"}`
              : "Payment status withheld (capture DISABLED)"
            : `Payment ${item.receipt.paymentStatus ?? "unsettled"}`,
        startedAt: item.startedAt,
        receiptId: item.receipt.receiptId,
        receiptNumber: item.receipt.receiptNumber,
        missingReceipt: missing,
        canDownloadReceipt: !missing && !refusesPaidClaim,
        downloadWithholdReason: refusesPaidClaim
          ? "Paid-invoice claim download refused while licensed payment capture stays DISABLED."
          : null,
      };
    }),
  };
}

export type SessionChromeModel = {
  title: string;
  liveActionsAllowed: boolean;
  paymentSuccessAllowed: boolean;
  availability: "live" | "missing" | "unavailable" | "unconfigured";
  message: string | null;
  detail: string;
  transportMode: string;
  paymentDisplayMode: string;
  statusLabel: string | null;
  acceptedImpliesCharging: false;
  observedImpliesPayment: false;
  session: {
    stationId: string;
    transactionId: string;
    evseId: number;
    lifecycleStatus: string;
    measurementFreshness: string;
    deliveredEnergyStatus: string;
    deliveredEnergyKwh: number | null;
    latestPowerKw: number | null;
    estimateStatus: string;
    estimatedCostLabel: string;
    mayClaimDefinitiveMeasurement: boolean;
    mayPoll: boolean;
  } | null;
};

export function buildSessionChromeModel(
  shell: DriverShellStatusSnapshot,
  liveSession?: LiveSessionSnapshot | null,
): SessionChromeModel {
  const baseDetail = `${shell.detail} Live remote start/stop stays DISABLED in the PWA chrome. Accepted≠charging; Observed≠payment.`;
  const denied = {
    title: "Session" as const,
    liveActionsAllowed: false,
    paymentSuccessAllowed: false,
    acceptedImpliesCharging: false as const,
    observedImpliesPayment: false as const,
    transportMode: "POLL_ONLY",
    paymentDisplayMode: "DISABLED",
  };

  if (!liveSession || liveSession.state === "unconfigured") {
    return {
      ...denied,
      availability: "unconfigured",
      message:
        liveSession?.message ??
        "Set DRIVER_SESSION_STATION_ID and DRIVER_SESSION_TRANSACTION_ID to poll a session.",
      detail: baseDetail,
      statusLabel: null,
      session: null,
    };
  }

  if (liveSession.state === "unavailable") {
    return {
      ...denied,
      availability: "unavailable",
      message: liveSession.message,
      detail: `${baseDetail} ${liveSession.interpretation.detail}`,
      statusLabel: null,
      session: null,
    };
  }

  if (liveSession.state === "missing") {
    return {
      ...denied,
      availability: "missing",
      message: liveSession.message,
      detail: `${baseDetail} ${liveSession.interpretation.detail}`,
      statusLabel: null,
      session: null,
    };
  }

  const { session, interpretation, statusLabel } = liveSession;
  // Payment display stays DISABLED — never surface settled-cost success copy.
  const estimatedCostLabel =
    mayShowPaymentSuccess() && interpretation.mayShowSettledCost
      ? session.estimatedCostLkr == null
        ? "Settlement estimate unavailable"
        : `Estimate LKR ${session.estimatedCostLkr}`
      : "Settlement estimate withheld (payment display DISABLED)";

  return {
    ...denied,
    availability: "live",
    message: null,
    detail: `${baseDetail} ${interpretation.detail}`,
    transportMode: session.transportMode,
    paymentDisplayMode: session.paymentDisplayMode,
    statusLabel,
    session: {
      stationId: session.stationId,
      transactionId: session.transactionId,
      evseId: session.evseId,
      lifecycleStatus: session.lifecycleStatus,
      measurementFreshness: session.measurementFreshness,
      deliveredEnergyStatus: session.deliveredEnergyStatus,
      deliveredEnergyKwh: interpretation.mayClaimDefinitiveMeasurement
        ? session.deliveredEnergyKwh
        : null,
      latestPowerKw: interpretation.mayClaimDefinitiveMeasurement
        ? session.latestPowerKw
        : null,
      estimateStatus: session.estimateStatus,
      estimatedCostLabel,
      mayClaimDefinitiveMeasurement: interpretation.mayClaimDefinitiveMeasurement,
      mayPoll: interpretation.mayPoll && !DriverFeatureGates.liveRemoteStartStop,
    },
  };
}

export type PaymentChromeModel = {
  title: string;
  captureEnabled: boolean;
  detail: string;
};

export function buildPaymentChromeModel(): PaymentChromeModel {
  return {
    title: "Payment",
    captureEnabled: false,
    detail:
      "Licensed payment capture stays DISABLED. This route renders a disabled state only.",
  };
}

export type VehiclesChromeModel = {
  title: string;
  availability: "live" | "empty" | "unavailable" | "unconfigured";
  message: string | null;
  catalogueMode: string;
  verifiedCatalogueAllowed: boolean;
  chargeCurveClaimAllowed: boolean;
  arrivalRangeClaimAllowed: boolean;
  detail: string;
  items: Array<{
    id: string;
    displayName: string;
    connectorStandard: string;
    powerType: string;
    attributeSource: string;
    isDefault: boolean;
    status: string;
  }>;
};

export function buildVehiclesChromeModel(
  snapshot: DriverVehiclesSnapshot,
): VehiclesChromeModel {
  const deniedClaims = {
    verifiedCatalogueAllowed: false,
    chargeCurveClaimAllowed: false,
    arrivalRangeClaimAllowed: false,
    catalogueMode: VEHICLE_CATALOGUE_MODE,
  };

  if (snapshot.state === "unconfigured") {
    return {
      title: "Vehicles",
      availability: "unconfigured",
      message: snapshot.message,
      detail: "USER_DECLARED vehicles only; verified catalogue stays gated.",
      items: [],
      ...deniedClaims,
    };
  }

  if (snapshot.state === "unavailable") {
    return {
      title: "Vehicles",
      availability: "unavailable",
      message: snapshot.message,
      detail: "Refusing charge curve / arrival range invent while UNVERIFIED_ONLY.",
      items: [],
      ...deniedClaims,
    };
  }

  const items = snapshot.vehicles.map(vehicle => ({
    id: vehicle.id,
    displayName: vehicle.displayName,
    connectorStandard: vehicle.connectorStandard ?? "UNKNOWN",
    powerType: vehicle.powerType ?? "UNKNOWN",
    attributeSource: vehicle.attributeSource,
    isDefault: vehicle.isDefault,
    status: vehicle.status,
  }));

  return {
    title: "Vehicles",
    availability: items.length === 0 ? "empty" : "live",
    message: null,
    detail:
      "Catalogue UNVERIFIED_ONLY. Charge curve and arrival range claims stay false.",
    catalogueMode: snapshot.catalogue.catalogueMode,
    verifiedCatalogueAllowed: false,
    chargeCurveClaimAllowed: false,
    arrivalRangeClaimAllowed: false,
    items,
  };
}
