/**
 * Fail-closed presentation for driver OIDC sign-in chrome.
 * Live remote start/stop and payment capture stay DISABLED regardless of session.
 */

import { DRIVER_NAV_ITEMS } from "./driver-routes";

export function driverReturnPath(value: unknown): string {
  const destination = DRIVER_NAV_ITEMS.find(item => item.path === value && item.id !== "sign-in"
    && item.id !== "quote" && item.id !== "charger");
  return destination?.path ?? "/discover";
}

export type DriverSignInAvailability = "ready" | "unavailable" | "signed-in";

export type DriverSignInChromeModel = {
  title: string;
  availability: DriverSignInAvailability;
  headline: string;
  detail: string;
  continueAllowed: boolean;
  signedInAs: string | null;
  returnPath: string;
};

export type DriverAuthGateModel = {
  requiresAuth: boolean;
  authenticated: boolean;
  title: string;
  detail: string;
  signInHref: string;
};

export function buildSignInChromeModel(input: {
  oidcConfigured: boolean;
  authenticated: boolean;
  displayName?: string | null;
  returnPath?: string | null;
}): DriverSignInChromeModel {
  const returnPath = driverReturnPath(input.returnPath);

  if (input.authenticated) {
    return {
      title: "Sign in",
      availability: "signed-in",
      headline: "You are signed in",
      detail:
        "Session is active for this driver PWA. Live remote start/stop and licensed payment capture stay DISABLED.",
      continueAllowed: false,
      signedInAs: input.displayName?.trim() || "Driver",
      returnPath,
    };
  }

  if (!input.oidcConfigured) {
    return {
      title: "Sign in",
      availability: "unavailable",
      headline: "Sign-in unavailable",
      detail:
        "OIDC is not configured for this driver PWA. Discovery stays readable; auth-required journeys stay gated.",
      continueAllowed: false,
      signedInAs: null,
      returnPath,
    };
  }

  return {
    title: "Sign in",
    availability: "ready",
    headline: "Sign in to VoltGrid",
    detail:
      "Use your identity provider to access session and history. Live charging and payments stay gated.",
    continueAllowed: true,
    signedInAs: null,
    returnPath,
  };
}

export function buildAuthGateModel(input: {
  requiresAuth: boolean;
  authenticated: boolean;
  routeLabel: string;
  returnPath?: string;
}): DriverAuthGateModel {
  if (!input.requiresAuth || input.authenticated) {
    return {
      requiresAuth: input.requiresAuth,
      authenticated: input.authenticated,
      title: input.routeLabel,
      detail: "",
      signInHref: "/sign-in",
    };
  }
  return {
    requiresAuth: true,
    authenticated: false,
    title: "Sign in required",
    detail: `${input.routeLabel} needs a signed-in driver session. Live remote start/stop stays DISABLED.`,
    signInHref: input.returnPath
      ? `/sign-in?returnTo=${encodeURIComponent(driverReturnPath(input.returnPath))}`
      : "/sign-in",
  };
}
