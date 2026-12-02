import { DriverFeatureGates } from "./driver-feature-gates";

export type DriverRouteId =
  | "discover"
  | "charger"
  | "qr"
  | "quote"
  | "session"
  | "history"
  | "reservations"
  | "route"
  | "accessibility"
  | "language"
  | "waitlist"
  | "micromobility"
  | "support"
  | "payment"
  | "vehicles"
  | "sign-in";

export type DriverNavItem = {
  id: DriverRouteId;
  path: string;
  labelKey: string;
  /** When true, UI may render but must not invoke live hardware/payment side effects. */
  liveAction: boolean;
  /** Route is visible in primary nav. */
  primary: boolean;
  requiresAuth: boolean;
};

/**
 * Mobile-first driver shell destinations. Shell can precede full journey;
 * gated routes must not enable live charging or payment capture.
 */
export const DRIVER_NAV_ITEMS: readonly DriverNavItem[] = [
  {
    id: "discover",
    path: "/discover",
    labelKey: "nav.discover",
    liveAction: false,
    primary: true,
    requiresAuth: false,
  },
  {
    id: "charger",
    path: "/chargers/[chargerId]",
    labelKey: "nav.charger",
    liveAction: false,
    primary: false,
    requiresAuth: false,
  },
  {
    id: "qr",
    path: "/qr",
    labelKey: "nav.qr",
    liveAction: false,
    primary: true,
    requiresAuth: false,
  },
  {
    id: "quote",
    path: "/quote",
    labelKey: "nav.quote",
    liveAction: false,
    primary: false,
    requiresAuth: false,
  },
  {
    id: "session",
    path: "/session",
    labelKey: "nav.session",
    liveAction: false,
    primary: true,
    requiresAuth: true,
  },
  {
    id: "history",
    path: "/history",
    labelKey: "nav.history",
    liveAction: false,
    primary: true,
    requiresAuth: true,
  },
  {
    id: "reservations",
    path: "/reservations",
    labelKey: "nav.reservations",
    liveAction: false,
    primary: false,
    requiresAuth: true,
  },
  {
    id: "route",
    path: "/route",
    labelKey: "nav.route",
    liveAction: false,
    primary: false,
    requiresAuth: true,
  },
  {
    id: "accessibility",
    path: "/accessibility",
    labelKey: "nav.accessibility",
    liveAction: false,
    primary: false,
    requiresAuth: false,
  },
  {
    id: "language",
    path: "/language",
    labelKey: "nav.language",
    liveAction: false,
    primary: false,
    requiresAuth: false,
  },
  {
    id: "waitlist",
    path: "/waitlist",
    labelKey: "nav.waitlist",
    liveAction: false,
    primary: false,
    requiresAuth: true,
  },
  {
    id: "micromobility",
    path: "/micromobility",
    labelKey: "nav.micromobility",
    liveAction: false,
    primary: false,
    requiresAuth: false,
  },
  {
    id: "support",
    path: "/support",
    labelKey: "nav.support",
    liveAction: false,
    primary: true,
    requiresAuth: false,
  },
  {
    id: "payment",
    path: "/payment",
    labelKey: "nav.payment",
    liveAction: false,
    primary: false,
    requiresAuth: true,
  },
  {
    id: "vehicles",
    path: "/vehicles",
    labelKey: "nav.vehicles",
    liveAction: false,
    primary: false,
    requiresAuth: true,
  },
  {
    id: "sign-in",
    path: "/sign-in",
    labelKey: "nav.signIn",
    liveAction: false,
    primary: false,
    requiresAuth: false,
  },
] as const;

export function primaryNavItems(): DriverNavItem[] {
  return DRIVER_NAV_ITEMS.filter((item) => item.primary);
}

export function resolveDriverRoute(pathname: string): DriverNavItem | undefined {
  const normalized = pathname.split("?")[0] || "/";
  return DRIVER_NAV_ITEMS.find((item) => {
    if (item.path.includes("[")) {
      const pattern = "^" + item.path.replace(/\[.*?]/g, "[^/]+") + "$";
      return new RegExp(pattern).test(normalized);
    }
    return item.path === normalized;
  });
}

/** Payment route may render a disabled state only while capture gate is off. */
export function isPaymentRouteEnabled(): boolean {
  return DriverFeatureGates.licensedPaymentCapture;
}

export function assertNoLiveNavActions(): void {
  const live = DRIVER_NAV_ITEMS.filter((item) => item.liveAction);
  if (live.length > 0) {
    throw new Error(`Live nav actions are not allowed in shell foundation: ${live.map((i) => i.id).join(",")}`);
  }
}
