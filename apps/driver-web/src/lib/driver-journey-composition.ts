import {
  interpretDriverCommandDecision,
  maySubmitLiveRemoteCommand,
  type DriverCommandDecisionPayload,
} from "./driver-command-policy";
import { isFeatureEnabled } from "./driver-feature-gates";
import {
  interpretDriverHistoryPage,
  mayExportHistory,
  type DriverHistoryPageLike,
} from "./driver-history-policy";
import {
  interpretDiscoveredSitePage,
  type DiscoveredSitePageLike,
} from "./discovery-list-policy";
import {
  interpretDriverShellStatus,
  type DriverShellStatusPayload,
} from "./driver-shell-status-policy";
import {
  interpretLiveSessionSnapshot,
  mayShowPaymentSuccess,
  type LiveSessionDecisionLike,
} from "./live-session-policy";
import {
  mayAttemptOfflineStart,
  maySubmitLiveRemoteCommandWhileDisconnected,
  shellMayCache,
  shellMayClaimAvailabilityOffline,
} from "./connectivity-resilience-policy";
import { DRIVER_NAV_ITEMS, isPaymentRouteEnabled, type DriverRouteId } from "./driver-routes";

export type DriverJourneyStepId =
  | "shell"
  | "connectivity"
  | "discover"
  | "charger"
  | "command"
  | "session"
  | "history"
  | "payment";

export type DriverJourneyStepResult = {
  step: DriverJourneyStepId;
  routeId: DriverRouteId;
  allowed: boolean;
  detail: string;
};

export type DriverJourneyConnectivityInput = {
  appOnline?: boolean;
  stationReachable?: boolean;
};

/**
 * Composes the residual driver journey over landed GraphQL/policy surfaces.
 * Live remote start/stop, licensed payments, map tiles, charger offline start,
 * and history export stay denied — including when GraphQL payloads claim LIVE.
 */
export function composeDriverJourney(input: {
  shellStatus?: DriverShellStatusPayload | null;
  discoveryPage?: DiscoveredSitePageLike | null;
  commandDecision?: DriverCommandDecisionPayload | null;
  liveSession?: LiveSessionDecisionLike | null;
  historyPage?: DriverHistoryPageLike | null;
  connectivity?: DriverJourneyConnectivityInput | null;
}): DriverJourneyStepResult[] {
  const shell = interpretDriverShellStatus(input.shellStatus);
  const discovery = interpretDiscoveredSitePage(input.discoveryPage);
  const command = input.commandDecision
    ? interpretDriverCommandDecision(input.commandDecision)
    : {
        mayObserveAsLive: false,
        mayObserveAsSimulator: false,
        messageKey: "charging.liveHardwareDisabled",
        disposition: "DENIED_LIVE_HARDWARE_DISABLED",
      };
  const session = interpretLiveSessionSnapshot(input.liveSession);
  const history = interpretDriverHistoryPage(input.historyPage);

  const appOnline = input.connectivity?.appOnline ?? true;
  const stationReachable = input.connectivity?.stationReachable ?? true;
  const connectivityClosed =
    !mayAttemptOfflineStart() &&
    !shellMayClaimAvailabilityOffline() &&
    !shellMayCache("financial") &&
    !maySubmitLiveRemoteCommandWhileDisconnected({
      appOnline: false,
      stationReachable: true,
    }) &&
    !maySubmitLiveRemoteCommandWhileDisconnected({
      appOnline: true,
      stationReachable: false,
    }) &&
    !maySubmitLiveRemoteCommandWhileDisconnected({ appOnline, stationReachable });

  return [
    {
      step: "shell",
      routeId: "discover",
      allowed: !shell.liveCapabilitiesEnabled && shell.shellRoutesDocumented,
      detail: shell.detail,
    },
    {
      step: "connectivity",
      routeId: "session",
      allowed: connectivityClosed,
      detail:
        !appOnline || !stationReachable
          ? "app/station offline denies live remote commands; charger offline start stays DISABLED"
          : "charger offline capability DISABLED; financial offline cache denied; live remote stays gated",
    },
    {
      step: "discover",
      routeId: "discover",
      allowed: !discovery.mayShowMapTiles,
      detail: `${discovery.detail}; sites=${discovery.sites.length}; definitiveFree=${discovery.definitiveFreeCount}`,
    },
    {
      step: "charger",
      routeId: "charger",
      allowed: !isFeatureEnabled("liveRemoteStartStop"),
      detail: "charger detail stays observation-only while live remote start/stop is gated",
    },
    {
      step: "command",
      routeId: "session",
      allowed: !maySubmitLiveRemoteCommand() && !command.mayObserveAsLive,
      detail: command.messageKey,
    },
    {
      step: "session",
      routeId: "session",
      allowed: !session.mayShowPaymentSuccess && !session.mayShowSettledCost,
      detail: session.detail,
    },
    {
      step: "history",
      routeId: "history",
      allowed: !mayExportHistory() && !history.mayExport && !history.mayClaimAnyPaidInvoice,
      detail: history.detail,
    },
    {
      step: "payment",
      routeId: "payment",
      allowed: !isPaymentRouteEnabled() && !mayShowPaymentSuccess(),
      detail: "licensed payment capture stays DISABLED",
    },
  ];
}

export function assertDriverJourneyFailClosed(
  steps: readonly DriverJourneyStepResult[],
): void {
  for (const step of steps) {
    if (!step.allowed) {
      throw new Error(`Driver journey step ${step.step} left a live gate open: ${step.detail}`);
    }
  }
  const navLive = DRIVER_NAV_ITEMS.filter(item => item.liveAction);
  if (navLive.length > 0) {
    throw new Error(`Driver nav still marks live actions: ${navLive.map(i => i.id).join(",")}`);
  }
}
