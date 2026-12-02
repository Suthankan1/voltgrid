import type { DriverHistorySnapshot } from "./driver-history-api";
import { mayExportHistory } from "./driver-history-policy";
import type { DriverShellStatusSnapshot } from "./driver-shell-status-policy";
import { primaryNavItems, type DriverNavItem } from "./driver-routes";
import { DriverFeatureGates } from "./driver-feature-gates";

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
  "nav.support": "Support",
  "nav.payment": "Payment",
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
  availability: "ready" | "gated";
  emptyTitle: string;
  emptyDescription: string;
};

export function buildDiscoverChromeModel(
  shell: DriverShellStatusSnapshot,
): DiscoverChromeModel {
  return {
    title: "Discover",
    gateDetail: shell.detail,
    mapTilesAllowed: false,
    liveRemoteAllowed: false,
    availability: "gated",
    emptyTitle: "List discovery only",
    emptyDescription:
      "Licensed map tiles stay DISABLED. Connect Station GraphQL discoverSites for list results — STALE/UNKNOWN never count as definitive free capacity.",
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
  detail: string;
};

export function buildSessionChromeModel(
  shell: DriverShellStatusSnapshot,
): SessionChromeModel {
  return {
    title: "Session",
    liveActionsAllowed: false,
    detail: `${shell.detail} Live remote start/stop stays DISABLED in the PWA chrome.`,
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
