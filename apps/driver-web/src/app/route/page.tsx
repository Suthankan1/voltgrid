import { PrivateDriverPage } from "@/components/private-driver-page";
import { DriverShell } from "@/components/driver-shell";
import { getAuthHeaders, getSession } from "@/lib/auth";
import { getDriverRoutePlanner } from "@/lib/route-planner-api";
import { buildRoutePlannerChromeModel } from "@/lib/route-planner-chrome";

export const dynamic = "force-dynamic";

export default async function RoutePlannerPage({
  searchParams,
}: {
  searchParams?: Promise<Record<string, string | string[] | undefined>>;
}) {
  const params = searchParams ? await searchParams : {};
  const planIdParam = params.planId;
  const planId = Array.isArray(planIdParam) ? planIdParam[0] : planIdParam;
  const session = await getSession();
  if (!session.isAuthenticated) return <PrivateDriverPage path="/route" title="Route planner" />;
  const organizationId = session.user?.activeOrganizationId ?? null;
  const authHeaders = await getAuthHeaders();
  const snapshot = await getDriverRoutePlanner({
    organizationId,
    planId: planId ?? process.env.DRIVER_ROUTE_PLAN_ID ?? null,
    authHeaders,
  });
  const model = buildRoutePlannerChromeModel(snapshot);

  return (
    <DriverShell activePath="/route">
      <h1 style={{ margin: "0 0 0.75rem", fontSize: "1.75rem", letterSpacing: "-0.02em" }}>
        {model.title}
      </h1>
      <p className="drv-muted" style={{ marginTop: 0 }}>
        Synthetic route plans only. Licensed map/routing provider stays disabled — no arrival SoC
        or charger-availability guarantee.
      </p>

      <div className="drv-alert" style={{ marginTop: "1rem" }} role="status">
        <strong>Route planner gates</strong>
        {model.gateDetail} Live provider: {String(model.liveProviderAllowed)}. Arrival SoC
        guaranteed: {String(model.arrivalSocGuaranteed)}. Charger availability guaranteed:{" "}
        {String(model.chargerAvailabilityGuaranteed)}.
      </div>

      <form method="get" action="/route" className="drv-panel">
        <label htmlFor="plan-id">Route plan ID</label>
        <input id="plan-id" name="planId" required defaultValue={planId} />
        <button className="drv-button" type="submit">View plan</button>
      </form>

      {model.availability === "unavailable" ? (
        <div className="drv-alert" style={{ marginTop: "1rem" }} role="alert">
          <strong>Unable to load route planner</strong>
          {model.message}
        </div>
      ) : null}

      {model.availability === "empty" ? (
        <section className="drv-panel" style={{ marginTop: "1rem" }} aria-label="Route planner">
          <h2 style={{ margin: "0 0 0.5rem", fontSize: "1rem" }}>{model.emptyTitle}</h2>
          <p className="drv-muted" style={{ margin: 0 }}>
            {model.emptyDescription}
          </p>
        </section>
      ) : null}

      {model.availability === "live" && model.plan ? (
        <section className="drv-panel" style={{ marginTop: "1rem" }} aria-label="Route plan">
          <h2 style={{ margin: "0 0 0.5rem", fontSize: "1rem" }}>
            Plan · {model.plan.status}
          </h2>
          <p className="drv-mono drv-muted" style={{ margin: "0 0 0.5rem" }}>
            {model.plan.id}
          </p>
          <p className="drv-muted" style={{ margin: "0 0 0.35rem" }}>
            Origin {model.plan.originLabel} → Dest {model.plan.destLabel}
          </p>
          <p className="drv-muted" style={{ margin: "0 0 0.35rem" }}>
            {model.plan.uncertaintyNote}
          </p>
          <p className="drv-muted" style={{ margin: "0 0 0.75rem" }}>
            Created {model.plan.createdAt} · SoC claim {String(model.plan.arrivalSocClaim)} ·
            Availability claim {String(model.plan.chargerAvailabilityClaim)}
          </p>
          <ul className="drv-list" aria-label="Route stops">
            {model.plan.stops.map(stop => (
              <li key={stop.id}>
                <p style={{ margin: 0, fontWeight: 600 }}>
                  Stop {stop.sequenceNo}
                  {stop.stationId ? ` · ${stop.stationId}` : ""} · {stop.freshnessStatus}
                </p>
                <p className="drv-mono drv-muted" style={{ margin: "0.35rem 0 0" }}>
                  {stop.coordinateLabel}
                  {stop.estimatedStopMinutes != null
                    ? ` · ~${stop.estimatedStopMinutes} min`
                    : ""}
                </p>
              </li>
            ))}
          </ul>
        </section>
      ) : null}
    </DriverShell>
  );
}
