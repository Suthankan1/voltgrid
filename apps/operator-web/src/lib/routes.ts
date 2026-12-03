import { decodePathIdentifier } from "./path-identifier";

export type NavGroupId = "workspace" | "support";

export type NavDestinationId =
  | "overview"
  | "stations"
  | "sessions"
  | "attention"
  | "tickets"
  | "gateway"
  | "lankaqr"
  | "promotions"
  | "v2g"
  | "micromobility"
  | "solar-bess"
  | "tariffs"
  | "load-management"
  | "host-sites"
  | "refunds"
  | "privacy"
  | "plug-and-charge"
  | "ocpi"
  | "partners"
  | "roaming"
  | "smart-charging"
  | "settlement"
  | "compliance"
  | "offline"
  | "commissioning"
  | "reimbursements"
  | "maintenance"
  | "allowances"
  | "sla"
  | "risk"
  | "fleets"
  | "admin"
  | "diagnostics"
  | "help";

export interface NavItem {
  id: NavDestinationId;
  group: NavGroupId;
  label: string;
  /** Canonical target route from docs/redesign/information-architecture.md. */
  canonicalHref: string;
  /** Implemented active route during the incremental redesign transition. */
  href: string | null;
  /** Milestone responsible for completing deferred routes. */
  deferredTo?: string;
  /** Concise note for deferred destinations. */
  statusNote?: string;
}

export const NAV_ITEMS: readonly NavItem[] = [
  {
    id: "overview",
    group: "workspace",
    label: "Overview",
    canonicalHref: "/",
    href: "/",
  },
  {
    id: "stations",
    group: "workspace",
    label: "Charging stations",
    canonicalHref: "/stations",
    href: "/stations",
  },
  {
    id: "sessions",
    group: "workspace",
    label: "Charging sessions",
    canonicalHref: "/sessions",
    href: "/sessions",
  },
  {
    id: "attention",
    group: "workspace",
    label: "Needs attention",
    canonicalHref: "/attention",
    href: "/attention",
  },
  {
    id: "tickets",
    group: "workspace",
    label: "Tickets",
    canonicalHref: "/tickets",
    href: "/tickets",
  },
  {
    id: "gateway",
    group: "workspace",
    label: "Licensed gateway",
    canonicalHref: "/gateway",
    href: "/gateway",
  },
  {
    id: "lankaqr",
    group: "workspace",
    label: "LANKAQR",
    canonicalHref: "/lankaqr",
    href: "/lankaqr",
  },
  {
    id: "promotions",
    group: "workspace",
    label: "Promotions",
    canonicalHref: "/promotions",
    href: "/promotions",
  },
  {
    id: "v2g",
    group: "workspace",
    label: "V2G / demand response",
    canonicalHref: "/v2g",
    href: "/v2g",
  },
  {
    id: "fleets",
    group: "workspace",
    label: "Fleets",
    canonicalHref: "/fleets",
    href: "/fleets",
  },
  {
    id: "risk",
    group: "workspace",
    label: "Risk review",
    canonicalHref: "/risk",
    href: "/risk",
  },
  {
    id: "sla",
    group: "workspace",
    label: "SLA analytics",
    canonicalHref: "/sla",
    href: "/sla",
  },
  {
    id: "allowances",
    group: "workspace",
    label: "Allowances",
    canonicalHref: "/allowances",
    href: "/allowances",
  },
  {
    id: "maintenance",
    group: "workspace",
    label: "Maintenance",
    canonicalHref: "/maintenance",
    href: "/maintenance",
  },
  {
    id: "reimbursements",
    group: "workspace",
    label: "Reimbursements",
    canonicalHref: "/reimbursements",
    href: "/reimbursements",
  },
  {
    id: "commissioning",
    group: "workspace",
    label: "Commissioning",
    canonicalHref: "/commissioning",
    href: "/commissioning",
  },
  {
    id: "offline",
    group: "workspace",
    label: "Offline resilience",
    canonicalHref: "/offline",
    href: "/offline",
  },
  {
    id: "compliance",
    group: "workspace",
    label: "Compliance",
    canonicalHref: "/compliance",
    href: "/compliance",
  },
  {
    id: "settlement",
    group: "workspace",
    label: "Settlement",
    canonicalHref: "/settlement",
    href: "/settlement",
  },
  {
    id: "smart-charging",
    group: "workspace",
    label: "Smart charging",
    canonicalHref: "/smart-charging",
    href: "/smart-charging",
  },
  {
    id: "roaming",
    group: "workspace",
    label: "Roaming",
    canonicalHref: "/roaming",
    href: "/roaming",
  },
  {
    id: "partners",
    group: "workspace",
    label: "Partners",
    canonicalHref: "/partners",
    href: "/partners",
  },
  {
    id: "ocpi",
    group: "workspace",
    label: "OCPI",
    canonicalHref: "/ocpi",
    href: "/ocpi",
  },
  {
    id: "plug-and-charge",
    group: "workspace",
    label: "Plug & Charge",
    canonicalHref: "/plug-and-charge",
    href: "/plug-and-charge",
  },
  {
    id: "privacy",
    group: "workspace",
    label: "Privacy",
    canonicalHref: "/privacy",
    href: "/privacy",
  },
  {
    id: "refunds",
    group: "workspace",
    label: "Refunds",
    canonicalHref: "/refunds",
    href: "/refunds",
  },
  {
    id: "host-sites",
    group: "workspace",
    label: "Host sites",
    canonicalHref: "/host-sites",
    href: "/host-sites",
  },
  {
    id: "load-management",
    group: "workspace",
    label: "Load management",
    canonicalHref: "/load-management",
    href: "/load-management",
  },
  {
    id: "tariffs",
    group: "workspace",
    label: "Tariffs",
    canonicalHref: "/tariffs",
    href: "/tariffs",
  },
  {
    id: "solar-bess",
    group: "workspace",
    label: "Solar / BESS",
    canonicalHref: "/solar-bess",
    href: "/solar-bess",
  },
  {
    id: "micromobility",
    group: "workspace",
    label: "Micromobility",
    canonicalHref: "/micromobility",
    href: "/micromobility",
  },
  {
    id: "diagnostics",
    group: "support",
    label: "Diagnostics",
    canonicalHref: "/diagnostics",
    href: "/diagnostics",
  },
  {
    id: "help",
    group: "support",
    label: "Help",
    canonicalHref: "/help",
    href: "/help",
  },
] as const;

export const NAV_GROUPS: ReadonlyArray<{
  id: NavGroupId;
  label: string;
  items: readonly NavItem[];
}> = [
  {
    id: "workspace",
    label: "Workspace",
    items: NAV_ITEMS.filter(item => item.group === "workspace"),
  },
  {
    id: "support",
    label: "Support",
    items: NAV_ITEMS.filter(item => item.group === "support"),
  },
];

export interface AdminNavItem {
  id: string;
  label: string;
  href: string;
  description: string;
}

export const ADMIN_NAV_ITEMS: readonly AdminNavItem[] = [
  {
    id: "organizations",
    label: "Organizations & Sites",
    href: "/admin/organizations",
    description: "Multi-tenant hierarchy, organization registry, and physical charging sites.",
  },
  {
    id: "members",
    label: "Members & Access Roles",
    href: "/admin/members",
    description: "Organization team members, role assignments, and permission boundaries.",
  },
  {
    id: "credentials",
    label: "Station Device Credentials",
    href: "/admin/credentials",
    description: "PBKDF2-salted station passwords, secure provisioning, and credential rotation.",
  },
  {
    id: "tokens",
    label: "RFID / Authorization Tokens",
    href: "/admin/tokens",
    description: "Issue, assign, and revoke tenant RFID tokens. Suffixes only — raw tokens never stored in the operator UI.",
  },
  {
    id: "wallet",
    label: "Wallet",
    href: "/admin/wallet",
    description:
      "PAY-04 sandbox wallet ledger. Live top-up/capture/payout stay DISABLED.",
  },
  {
    id: "offline-local-list",
    label: "Offline local list",
    href: "/admin/offline-local-list",
    description:
      "AUTH-02 OfflineLocalListMode gate. SendLocalList and offline idToken authorize stay DISABLED.",
  },
  {
    id: "site-geospatial",
    label: "Site geospatial",
    href: "/admin/site-geospatial",
    description:
      "CORE-02 optional site coordinates. Licensed map tiles stay DISABLED; unknown remains unknown.",
  },
  {
    id: "notifications",
    label: "Notification outbox",
    href: "/admin/notifications",
    description:
      "OPS-03 redacted notification outbox. Paid providers stay DISABLED; SENT_LOCAL is not remote delivery.",
  },
  {
    id: "audit",
    label: "Administrative Audit Trail",
    href: "/admin/audit",
    description: "Immutable chronological record of administrative actions and tenant security events.",
  },
] as const;

export interface BreadcrumbItem {
  label: string;
  href?: string;
  mono?: boolean;
  current?: boolean;
}

export interface RouteMeta {
  activeNav: NavDestinationId | null;
  contextNav: NavDestinationId | null;
  breadcrumbs: BreadcrumbItem[];
}

export function buildStationHref(stationId: string): string {
  return `/stations/${encodeURIComponent(stationId)}`;
}

export function buildStationRegistrationHref(
  returnPath?: string | null,
): string {
  const safeReturn = sanitizeStationsReturnPath(returnPath);
  if (!safeReturn || safeReturn === "/stations") {
    return "/stations/new";
  }
  const params = new URLSearchParams({ returnTo: safeReturn });
  return `/stations/new?${params.toString()}`;
}

export function buildSessionHref(stationId: string, sessionId: string): string {
  return buildCanonicalSessionHref(stationId, sessionId);
}

export function buildCanonicalSessionHref(stationId: string, sessionId: string): string {
  return `/stations/${encodeURIComponent(stationId)}/sessions/${encodeURIComponent(sessionId)}`;
}

export interface RouteMigrationEntry {
  canonical: string;
  legacy: string | null;
  activeDuringUi102: string | null;
  redirectActive: boolean;
  targetMilestone: string;
}

/**
 * Documents canonical-to-legacy route compatibility during the incremental redesign.
 * Redirects to unimplemented canonical destinations remain inactive until their target slice ships.
 */
export const ROUTE_COMPATIBILITY_PLAN: readonly RouteMigrationEntry[] = [
  {
    canonical: "/",
    legacy: null,
    activeDuringUi102: "/",
    redirectActive: false,
    targetMilestone: "UI-103",
  },
  {
    canonical: "/stations",
    legacy: "/?q=...&status=...",
    activeDuringUi102: "/stations",
    redirectActive: true,
    targetMilestone: "UI-104",
  },
  {
    canonical: "/stations/new",
    legacy: null,
    activeDuringUi102: "/stations/new",
    redirectActive: false,
    targetMilestone: "UI-106",
  },
  {
    canonical: "/stations/[stationId]",
    legacy: null,
    activeDuringUi102: "/stations/[stationId]",
    redirectActive: false,
    targetMilestone: "UI-105",
  },
  {
    canonical: "/sessions",
    legacy: "/transactions",
    activeDuringUi102: "/sessions",
    redirectActive: true,
    targetMilestone: "UI-107",
  },
  {
    canonical: "/stations/[stationId]/sessions/[sessionId]",
    legacy: "/stations/[stationId]/transactions/[transactionId]",
    activeDuringUi102: "/stations/[stationId]/transactions/[transactionId]",
    redirectActive: true,
    targetMilestone: "UI-108",
  },
  {
    canonical: "/attention",
    legacy: null,
    activeDuringUi102: null,
    redirectActive: true,
    targetMilestone: "UI-109",
  },
  {
    canonical: "/tickets",
    legacy: null,
    activeDuringUi102: null,
    redirectActive: true,
    targetMilestone: "OPS-02",
  },
  {
    canonical: "/gateway",
    legacy: null,
    activeDuringUi102: null,
    redirectActive: true,
    targetMilestone: "PAY-02",
  },
  {
    canonical: "/lankaqr",
    legacy: null,
    activeDuringUi102: null,
    redirectActive: true,
    targetMilestone: "PAY-03",
  },
  {
    canonical: "/promotions",
    legacy: null,
    activeDuringUi102: null,
    redirectActive: true,
    targetMilestone: "PAY-07",
  },
  {
    canonical: "/v2g",
    legacy: null,
    activeDuringUi102: null,
    redirectActive: true,
    targetMilestone: "ENR-04",
  },
  {
    canonical: "/fleets",
    legacy: null,
    activeDuringUi102: null,
    redirectActive: true,
    targetMilestone: "FLT-01",
  },
  {
    canonical: "/risk",
    legacy: null,
    activeDuringUi102: null,
    redirectActive: true,
    targetMilestone: "ADM-04",
  },
  {
    canonical: "/sla",
    legacy: null,
    activeDuringUi102: null,
    redirectActive: true,
    targetMilestone: "OPS-04",
  },
  {
    canonical: "/allowances",
    legacy: null,
    activeDuringUi102: null,
    redirectActive: true,
    targetMilestone: "FLT-02",
  },
  {
    canonical: "/maintenance",
    legacy: null,
    activeDuringUi102: null,
    redirectActive: true,
    targetMilestone: "OPS-06",
  },
  {
    canonical: "/reimbursements",
    legacy: null,
    activeDuringUi102: null,
    redirectActive: true,
    targetMilestone: "FLT-03",
  },
  {
    canonical: "/commissioning",
    legacy: null,
    activeDuringUi102: null,
    redirectActive: true,
    targetMilestone: "HOST-02",
  },
  {
    canonical: "/offline",
    legacy: null,
    activeDuringUi102: null,
    redirectActive: true,
    targetMilestone: "OPS-05",
  },
  {
    canonical: "/compliance",
    legacy: null,
    activeDuringUi102: null,
    redirectActive: true,
    targetMilestone: "ADM-01",
  },
  {
    canonical: "/settlement",
    legacy: null,
    activeDuringUi102: null,
    redirectActive: true,
    targetMilestone: "ADM-05",
  },
  {
    canonical: "/smart-charging",
    legacy: null,
    activeDuringUi102: null,
    redirectActive: true,
    targetMilestone: "ENR-02",
  },
  {
    canonical: "/roaming",
    legacy: null,
    activeDuringUi102: null,
    redirectActive: true,
    targetMilestone: "INT-02",
  },
  {
    canonical: "/partners",
    legacy: null,
    activeDuringUi102: null,
    redirectActive: true,
    targetMilestone: "INT-03",
  },
  {
    canonical: "/ocpi",
    legacy: null,
    activeDuringUi102: null,
    redirectActive: true,
    targetMilestone: "INT-01",
  },
  {
    canonical: "/plug-and-charge",
    legacy: null,
    activeDuringUi102: null,
    redirectActive: true,
    targetMilestone: "INT-04",
  },
  {
    canonical: "/privacy",
    legacy: null,
    activeDuringUi102: null,
    redirectActive: true,
    targetMilestone: "ADM-02",
  },
  {
    canonical: "/refunds",
    legacy: null,
    activeDuringUi102: null,
    redirectActive: true,
    targetMilestone: "PAY-06",
  },
  {
    canonical: "/host-sites",
    legacy: null,
    activeDuringUi102: null,
    redirectActive: true,
    targetMilestone: "HOST-01",
  },
  {
    canonical: "/load-management",
    legacy: null,
    activeDuringUi102: null,
    redirectActive: true,
    targetMilestone: "ENR-01",
  },
  {
    canonical: "/tariffs",
    legacy: null,
    activeDuringUi102: null,
    redirectActive: true,
    targetMilestone: "PAY-01",
  },
  {
    canonical: "/solar-bess",
    legacy: null,
    activeDuringUi102: null,
    redirectActive: true,
    targetMilestone: "ENR-03",
  },
  {
    canonical: "/micromobility",
    legacy: null,
    activeDuringUi102: null,
    redirectActive: true,
    targetMilestone: "MIC-01",
  },
  {
    canonical: "/diagnostics",
    legacy: "/operations",
    activeDuringUi102: "/operations",
    redirectActive: true,
    targetMilestone: "UI-109",
  },
  {
    canonical: "/help",
    legacy: null,
    activeDuringUi102: null,
    redirectActive: true,
    targetMilestone: "UI-109",
  },
] as const;

/**
 * Validates an internal navigation return path, rejecting open redirects,
 * protocol-relative paths, backslashes, and control characters without double-decoding.
 */
export function sanitizeInternalReturnPath(
  candidate: string | null | undefined,
  fallback = "/",
): string {
  if (typeof candidate !== "string") {
    return fallback;
  }

  const trimmed = candidate.trim();
  if (
    !trimmed.startsWith("/") ||
    trimmed.startsWith("//") ||
    trimmed.startsWith("/\\") ||
    trimmed.includes("\\") ||
    /[\u0000-\u001F\u007F]/.test(trimmed)
  ) {
    return fallback;
  }

  try {
    const parsed = new URL(trimmed, "http://localhost");
    if (parsed.origin !== "http://localhost") {
      return fallback;
    }
    return `${parsed.pathname}${parsed.search}${parsed.hash}`;
  } catch {
    return fallback;
  }
}

export function operatorReturnPath(candidate: string | null | undefined): string {
  const path = sanitizeInternalReturnPath(candidate).split(/[?#]/, 1)[0];
  const destinations = ["/admin", ...NAV_ITEMS.map(item => item.href), ...ADMIN_NAV_ITEMS.map(item => item.href)];
  if (destinations.includes(path) || ["/stations/", "/sessions/", "/transactions/"].some(prefix => path.startsWith(prefix))) {
    return path;
  }
  return "/";
}

export function sanitizeStationsReturnPath(
  candidate: string | string[] | null | undefined,
): string | null {
  const raw = Array.isArray(candidate) ? candidate[0] : candidate;
  const sanitized = sanitizeInternalReturnPath(raw, "");
  if (!sanitized) {
    return null;
  }
  if (
    sanitized === "/stations" ||
    sanitized.startsWith("/stations?") ||
    sanitized === "/attention" ||
    sanitized === "/tickets" ||
    sanitized.startsWith("/tickets?")
  ) {
    return sanitized;
  }
  return null;
}

export function stationReturnLabel(href: string): string {
  if (href === "/attention") return "Back to Needs attention";
  if (href === "/tickets" || href.startsWith("/tickets?")) return "Back to tickets";
  return "Back to charging stations";
}

export function isNavItemActive(
  item: NavItem,
  routeMeta: RouteMeta,
): boolean {
  return item.href !== null && routeMeta.activeNav === item.id;
}

export function isNavItemContextActive(
  item: NavItem,
  routeMeta: RouteMeta,
): boolean {
  return routeMeta.contextNav === item.id && routeMeta.activeNav !== item.id;
}

/**
 * Resolves active navigation state and safe breadcrumbs from the current pathname.
 * Decodes dynamic path identifiers once via `decodePathIdentifier` without fabricating names.
 */
export function resolveRouteMeta(pathname: string): RouteMeta {
  const cleanPath = pathname.split("?")[0]?.split("#")[0] ?? "/";

  if (cleanPath === "/") {
    return {
      activeNav: "overview",
      contextNav: null,
      breadcrumbs: [{ label: "Overview", current: true }],
    };
  }

  if (cleanPath === "/transactions" || cleanPath === "/sessions") {
    return {
      activeNav: "sessions",
      contextNav: null,
      breadcrumbs: [
        { label: "Overview", href: "/" },
        { label: "Charging sessions", current: true },
      ],
    };
  }

  if (cleanPath === "/attention") {
    return {
      activeNav: "attention",
      contextNav: null,
      breadcrumbs: [
        { label: "Overview", href: "/" },
        { label: "Needs attention", current: true },
      ],
    };
  }

  if (cleanPath === "/tickets") {
    return {
      activeNav: "tickets",
      contextNav: null,
      breadcrumbs: [
        { label: "Overview", href: "/" },
        { label: "Tickets", current: true },
      ],
    };
  }
  if (cleanPath === "/gateway") {
    return {
      activeNav: "gateway",
      contextNav: null,
      breadcrumbs: [
        { label: "Overview", href: "/" },
        { label: "Licensed gateway", current: true },
      ],
    };
  }
  if (cleanPath === "/lankaqr") {
    return {
      activeNav: "lankaqr",
      contextNav: null,
      breadcrumbs: [
        { label: "Overview", href: "/" },
        { label: "LANKAQR", current: true },
      ],
    };
  }
  if (cleanPath === "/promotions") {
    return {
      activeNav: "promotions",
      contextNav: null,
      breadcrumbs: [
        { label: "Overview", href: "/" },
        { label: "Promotions", current: true },
      ],
    };
  }

  if (cleanPath === "/v2g") {
    return {
      activeNav: "v2g",
      contextNav: null,
      breadcrumbs: [
        { label: "Overview", href: "/" },
        { label: "V2G / demand response", current: true },
      ],
    };
  }

  if (cleanPath === "/fleets") {
    return {
      activeNav: "fleets",
      contextNav: null,
      breadcrumbs: [
        { label: "Overview", href: "/" },
        { label: "Fleets", current: true },
      ],
    };
  }

  if (cleanPath === "/risk") {
    return {
      activeNav: "risk",
      contextNav: null,
      breadcrumbs: [
        { label: "Overview", href: "/" },
        { label: "Risk review", current: true },
      ],
    };
  }

  if (cleanPath === "/sla") {
    return {
      activeNav: "sla",
      contextNav: null,
      breadcrumbs: [
        { label: "Overview", href: "/" },
        { label: "SLA analytics", current: true },
      ],
    };
  }

  if (cleanPath === "/allowances") {
    return {
      activeNav: "allowances",
      contextNav: null,
      breadcrumbs: [
        { label: "Overview", href: "/" },
        { label: "Allowances", current: true },
      ],
    };
  }

  if (cleanPath === "/maintenance") {
    return {
      activeNav: "maintenance",
      contextNav: null,
      breadcrumbs: [
        { label: "Overview", href: "/" },
        { label: "Maintenance", current: true },
      ],
    };
  }

  if (cleanPath === "/reimbursements") {
    return {
      activeNav: "reimbursements",
      contextNav: null,
      breadcrumbs: [
        { label: "Overview", href: "/" },
        { label: "Reimbursements", current: true },
      ],
    };
  }

  if (cleanPath === "/commissioning") {
    return {
      activeNav: "commissioning",
      contextNav: null,
      breadcrumbs: [
        { label: "Overview", href: "/" },
        { label: "Commissioning", current: true },
      ],
    };
  }

  if (cleanPath === "/offline") {
    return {
      activeNav: "offline",
      contextNav: null,
      breadcrumbs: [
        { label: "Overview", href: "/" },
        { label: "Offline resilience", current: true },
      ],
    };
  }

  if (cleanPath === "/compliance") {
    return {
      activeNav: "compliance",
      contextNav: null,
      breadcrumbs: [
        { label: "Overview", href: "/" },
        { label: "Compliance", current: true },
      ],
    };
  }

  if (cleanPath === "/settlement") {
    return {
      activeNav: "settlement",
      contextNav: null,
      breadcrumbs: [
        { label: "Overview", href: "/" },
        { label: "Settlement", current: true },
      ],
    };
  }

  if (cleanPath === "/smart-charging") {
    return {
      activeNav: "smart-charging",
      contextNav: null,
      breadcrumbs: [
        { label: "Overview", href: "/" },
        { label: "Smart charging", current: true },
      ],
    };
  }

  if (cleanPath === "/roaming") {
    return {
      activeNav: "roaming",
      contextNav: null,
      breadcrumbs: [
        { label: "Overview", href: "/" },
        { label: "Roaming", current: true },
      ],
    };
  }

  if (cleanPath === "/partners") {
    return {
      activeNav: "partners",
      contextNav: null,
      breadcrumbs: [
        { label: "Overview", href: "/" },
        { label: "Partners", current: true },
      ],
    };
  }

  if (cleanPath === "/ocpi") {
    return {
      activeNav: "ocpi",
      contextNav: null,
      breadcrumbs: [
        { label: "Overview", href: "/" },
        { label: "OCPI", current: true },
      ],
    };
  }

  if (cleanPath === "/plug-and-charge") {
    return {
      activeNav: "plug-and-charge",
      contextNav: null,
      breadcrumbs: [
        { label: "Overview", href: "/" },
        { label: "Plug & Charge", current: true },
      ],
    };
  }

  if (cleanPath === "/privacy") {
    return {
      activeNav: "privacy",
      contextNav: null,
      breadcrumbs: [
        { label: "Overview", href: "/" },
        { label: "Privacy", current: true },
      ],
    };
  }

  if (cleanPath === "/refunds") {
    return {
      activeNav: "refunds",
      contextNav: null,
      breadcrumbs: [
        { label: "Overview", href: "/" },
        { label: "Refunds", current: true },
      ],
    };
  }

  if (cleanPath === "/host-sites") {
    return {
      activeNav: "host-sites",
      contextNav: null,
      breadcrumbs: [
        { label: "Overview", href: "/" },
        { label: "Host sites", current: true },
      ],
    };
  }

  if (cleanPath === "/load-management") {
    return {
      activeNav: "load-management",
      contextNav: null,
      breadcrumbs: [
        { label: "Overview", href: "/" },
        { label: "Load management", current: true },
      ],
    };
  }

  if (cleanPath === "/tariffs") {
    return {
      activeNav: "tariffs",
      contextNav: null,
      breadcrumbs: [
        { label: "Overview", href: "/" },
        { label: "Tariffs", current: true },
      ],
    };
  }

  if (cleanPath === "/solar-bess") {
    return {
      activeNav: "solar-bess",
      contextNav: null,
      breadcrumbs: [
        { label: "Overview", href: "/" },
        { label: "Solar / BESS", current: true },
      ],
    };
  }

  if (cleanPath === "/micromobility") {
    return {
      activeNav: "micromobility",
      contextNav: null,
      breadcrumbs: [
        { label: "Overview", href: "/" },
        { label: "Micromobility", current: true },
      ],
    };
  }

  if (cleanPath === "/operations" || cleanPath === "/diagnostics") {
    return {
      activeNav: "diagnostics",
      contextNav: null,
      breadcrumbs: [
        { label: "Overview", href: "/" },
        { label: "Diagnostics", current: true },
      ],
    };
  }

  if (cleanPath === "/help") {
    return {
      activeNav: "help",
      contextNav: null,
      breadcrumbs: [
        { label: "Overview", href: "/" },
        { label: "Help", current: true },
      ],
    };
  }

  if (cleanPath === "/login") {
    return {
      activeNav: null,
      contextNav: null,
      breadcrumbs: [
        { label: "Overview", href: "/" },
        { label: "Sign in", current: true },
      ],
    };
  }

  if (cleanPath === "/admin" || cleanPath.startsWith("/admin/")) {
    const isRoot = cleanPath === "/admin";
    const sub = cleanPath.split("/")[2];
    const subLabel =
      sub === "organizations"
        ? "Organizations & Sites"
        : sub === "members"
        ? "Members & Roles"
        : sub === "credentials"
        ? "Station Credentials"
        : sub === "tokens"
        ? "RFID / Authorization Tokens"
        : sub === "wallet"
        ? "Wallet"
        : sub === "offline-local-list"
        ? "Offline local list"
        : sub === "site-geospatial"
        ? "Site geospatial"
        : sub === "notifications"
        ? "Notification outbox"
        : sub === "audit"
        ? "Audit Trail"
        : "Administration";

    return {
      activeNav: "admin",
      contextNav: null,
      breadcrumbs: isRoot
        ? [
            { label: "Overview", href: "/" },
            { label: "Administration", current: true },
          ]
        : [
            { label: "Overview", href: "/" },
            { label: "Administration", href: "/admin" },
            { label: subLabel, current: true },
          ],
    };
  }

  if (cleanPath === "/stations") {
    return {
      activeNav: "stations",
      contextNav: null,
      breadcrumbs: [
        { label: "Overview", href: "/" },
        { label: "Charging stations", current: true },
      ],
    };
  }

  if (cleanPath === "/stations/new") {
    return {
      activeNav: null,
      contextNav: "stations",
      breadcrumbs: [
        { label: "Overview", href: "/" },
        { label: "Stations", href: "/stations" },
        { label: "Add station", current: true },
      ],
    };
  }

  const segments = cleanPath.split("/").filter(Boolean);

  if (segments[0] === "stations" && segments.length >= 2) {
    const decodedStationId = decodePathIdentifier(segments[1]);
    const stationLabel = decodedStationId ?? "Invalid station";

    if (
      segments.length === 4 &&
      (segments[2] === "transactions" || segments[2] === "sessions")
    ) {
      const decodedSessionId = decodePathIdentifier(segments[3]);
      const sessionLabel = decodedSessionId ?? "Invalid session";

      return {
        activeNav: "sessions",
        contextNav: null,
        breadcrumbs: [
          { label: "Overview", href: "/" },
          { label: "Charging sessions", href: "/sessions" },
          ...(decodedStationId
            ? [{ label: stationLabel, href: buildStationHref(decodedStationId), mono: true }]
            : [{ label: stationLabel, mono: true }]),
          { label: sessionLabel, mono: true, current: true },
        ],
      };
    }

    if (segments.length === 2) {
      return {
        activeNav: null,
        contextNav: "stations",
        breadcrumbs: [
          { label: "Overview", href: "/" },
          { label: "Stations", href: "/stations" },
          { label: stationLabel, mono: true, current: true },
        ],
      };
    }
  }

  return {
    activeNav: null,
    contextNav: null,
    breadcrumbs: [
      { label: "Overview", href: "/" },
      { label: "Page", current: true },
    ],
  };
}
