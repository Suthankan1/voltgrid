import { AuthGateBanner } from "@/components/auth-gate";
import { DriverShell } from "@/components/driver-shell";
import { SimulatorCommandPanel } from "@/components/session/simulator-command-panel";
import { getAuthHeaders, getSession } from "@/lib/auth";
import { buildAuthGateModel } from "@/lib/driver-auth-chrome";
import { buildSessionChromeModel } from "@/lib/driver-chrome-model";
import { buildDriverCommandChromeModel } from "@/lib/driver-command-model";
import { getDriverLiveSession } from "@/lib/live-session-api";
import { getDriverShellStatus } from "@/lib/driver-shell-status-api";

export const dynamic = "force-dynamic";

export default async function SessionPage({ searchParams }: {
  searchParams: Promise<{ stationId?: string | string[]; transactionId?: string | string[] }>;
}) {
  const session = await getSession();
  const gate = buildAuthGateModel({
    requiresAuth: true,
    authenticated: session.isAuthenticated,
    routeLabel: "Session",
    returnPath: "/session",
  });

  if (!session.isAuthenticated) {
    return (
      <DriverShell activePath="/session">
        <h1 style={{ margin: "0 0 0.75rem", fontSize: "1.75rem", letterSpacing: "-0.02em" }}>
          Session
        </h1>
        <p className="drv-muted" style={{ marginTop: 0 }}>
          Poll-only live session projection. Accepted≠charging; Observed≠payment. Live remote
          start/stop stays DISABLED.
        </p>
        <AuthGateBanner model={gate} />
      </DriverShell>
    );
  }

  const organizationId = session.user?.activeOrganizationId ?? null;
  const authHeaders = await getAuthHeaders();
  const params = await searchParams;
  const [shell, liveSession] = await Promise.all([
    getDriverShellStatus(organizationId, authHeaders),
    getDriverLiveSession({
      organizationId,
      authHeaders,
      stationId: Array.isArray(params.stationId) ? "" : params.stationId,
      transactionId: Array.isArray(params.transactionId) ? "" : params.transactionId,
    }),
  ]);
  const model = buildSessionChromeModel(shell, liveSession);
  const commandChrome = buildDriverCommandChromeModel({
    stationId: model.session?.stationId,
    evseId: model.session?.evseId,
    ownedSessionTransactionId: model.session?.transactionId,
  });

  return (
    <DriverShell activePath="/session">
      <h1 style={{ margin: "0 0 0.75rem", fontSize: "1.75rem", letterSpacing: "-0.02em" }}>
        {model.title}
      </h1>
      <p className="drv-muted" style={{ marginTop: 0 }}>
        Poll-only live session projection. Accepted≠charging; Observed≠payment. Live remote
        start/stop stays DISABLED. SIMULATOR evaluate is sandbox observe only.
      </p>

      <div className="drv-alert" style={{ marginTop: "1rem" }} role="status">
        <strong>Session gates</strong>
        {model.detail} Live actions: {String(model.liveActionsAllowed)}. Payment success:{" "}
        {String(model.paymentSuccessAllowed)}. Transport {model.transportMode}; payment display{" "}
        {model.paymentDisplayMode}.
      </div>

      {model.availability === "unconfigured" ? (
        <section className="drv-panel" style={{ marginTop: "1rem" }}>
          <h2 style={{ margin: "0 0 0.5rem", fontSize: "1rem" }}>No session target</h2>
          <p className="drv-muted" style={{ margin: 0 }}>
            {model.message}
          </p>
        </section>
      ) : null}

      {model.availability === "unavailable" ? (
        <div className="drv-alert" style={{ marginTop: "1rem" }} role="alert">
          <strong>Unable to load live session</strong>
          {model.message}
        </div>
      ) : null}

      {model.availability === "missing" ? (
        <section className="drv-panel" style={{ marginTop: "1rem" }}>
          <h2 style={{ margin: "0 0 0.5rem", fontSize: "1rem" }}>Session not found</h2>
          <p className="drv-muted" style={{ margin: 0 }}>
            {model.message} Energy and cost are never invented for missing sessions.
          </p>
        </section>
      ) : null}

      {model.availability === "live" && model.session ? (
        <section className="drv-panel" style={{ marginTop: "1rem" }} aria-label="Live session">
          <h2 style={{ margin: "0 0 0.5rem", fontSize: "1rem" }}>
            {model.session.stationId} · EVSE {model.session.evseId}
          </h2>
          <p className="drv-mono drv-muted" style={{ margin: "0.35rem 0 0" }}>
            {model.session.transactionId}
          </p>
          <p className="drv-muted" style={{ margin: "0.35rem 0 0" }}>
            Lifecycle {model.session.lifecycleStatus}
            {model.statusLabel ? ` · ${model.statusLabel}` : ""}
          </p>
          <p className="drv-muted" style={{ margin: "0.35rem 0 0" }}>
            Freshness {model.session.measurementFreshness} · energy{" "}
            {model.session.deliveredEnergyStatus}
            {model.session.mayClaimDefinitiveMeasurement &&
            model.session.deliveredEnergyKwh !== null
              ? ` · ${model.session.deliveredEnergyKwh} kWh`
              : " · definitive kWh withheld"}
          </p>
          <p className="drv-muted" style={{ margin: "0.35rem 0 0" }}>
            Power{" "}
            {model.session.mayClaimDefinitiveMeasurement && model.session.latestPowerKw !== null
              ? `${model.session.latestPowerKw} kW`
              : "withheld until FRESH+KNOWN"}
          </p>
          <p className="drv-muted" style={{ margin: "0.35rem 0 0" }}>
            Estimate {model.session.estimateStatus}: {model.session.estimatedCostLabel}
          </p>
          <p className="drv-muted" style={{ margin: "0.65rem 0 0" }}>
            May poll: {String(model.session.mayPoll)}. Accepted≠charging:{" "}
            {String(!model.acceptedImpliesCharging)}. Observed≠payment:{" "}
            {String(!model.observedImpliesPayment)}.
          </p>
        </section>
      ) : null}

      {organizationId ? (
        <SimulatorCommandPanel organizationId={organizationId} chrome={commandChrome} />
      ) : (
        <section className="drv-panel" style={{ marginTop: "1rem" }}>
          <h2 style={{ margin: "0 0 0.5rem", fontSize: "1rem" }}>Remote start/stop</h2>
          <p className="drv-muted" style={{ margin: 0 }}>
            Set an active organization to evaluate sandbox start/stop. Live hardware stays
            DISABLED.
          </p>
        </section>
      )}
    </DriverShell>
  );
}
