import { PrivateDriverPage } from "@/components/private-driver-page";
import { DriverShell } from "@/components/driver-shell";
import { getDriverWaitlist, parseWaitlistTarget } from "@/lib/waitlist-api";
import { buildWaitlistChromeModel } from "@/lib/waitlist-chrome";
import { getAuthHeaders, getSession } from "@/lib/auth";

export const dynamic = "force-dynamic";

export default async function WaitlistPage({ searchParams }: {
  searchParams: Promise<{ stationId?: string | string[]; evseId?: string | string[] }>;
}) {
  const session = await getSession();
  if (!session.isAuthenticated) return <PrivateDriverPage path="/waitlist" title="Waitlist" />;
  const organizationId = session.user?.activeOrganizationId ?? null;
  const authHeaders = await getAuthHeaders();
  const { stationId, evseId } = await searchParams;
  const selected = stationId !== undefined || evseId !== undefined;
  const target = selected ? parseWaitlistTarget(stationId, evseId) : undefined;
  const snapshot = await getDriverWaitlist({ organizationId, authHeaders, target });
  const model = buildWaitlistChromeModel(snapshot);

  return (
    <DriverShell activePath="/waitlist">
      <h1 style={{ margin: "0 0 0.75rem", fontSize: "1.75rem", letterSpacing: "-0.02em" }}>
        {model.title}
      </h1>
      <p className="drv-muted" style={{ marginTop: 0 }}>
        Opt-in EVSE queue. Distinct from reservations — start time is never guaranteed.
      </p>

      <div className="drv-alert" style={{ marginTop: "1rem" }} role="status">
        <strong>Waitlist gates</strong>
        {model.gateDetail} Guaranteed start: {String(model.guaranteedStartEnabled)}. ETA uncertain:{" "}
        {String(model.etaAlwaysUncertain)}.
      </div>

      <form action="/waitlist" method="get" className="drv-panel">
        <label>Station ID <input name="stationId" required defaultValue={snapshot.target?.stationId} /></label>
        <label>EVSE ID <input name="evseId" type="number" min="1" max="2147483647" step="1" required defaultValue={snapshot.target?.evseId} /></label>
        <button className="drv-button" type="submit">View my entry</button>
      </form>
      {selected && !target && <p role="alert">Enter a station ID and a positive EVSE number.</p>}

      {model.targetLabel ? (
        <p className="drv-mono drv-muted" style={{ marginTop: "0.75rem" }}>
          Target {model.targetLabel}
        </p>
      ) : null}

      {model.availability === "unavailable" ? (
        <div className="drv-alert" style={{ marginTop: "1rem" }} role="alert">
          <strong>Unable to load waitlist</strong>
          {model.message}
        </div>
      ) : null}

      {model.availability === "unconfigured" ? (
        <section className="drv-panel" style={{ marginTop: "1rem" }}>
          <h2 style={{ margin: "0 0 0.5rem", fontSize: "1rem" }}>No EVSE selected</h2>
          <p className="drv-muted" style={{ margin: 0 }}>
            {model.message}
          </p>
        </section>
      ) : null}

      {model.availability === "empty" ? (
        <section className="drv-panel" style={{ marginTop: "1rem" }} aria-label="Waitlist">
          <h2 style={{ margin: "0 0 0.5rem", fontSize: "1rem" }}>{model.emptyTitle}</h2>
          <p className="drv-muted" style={{ margin: 0 }}>
            {model.emptyDescription}
          </p>
        </section>
      ) : null}

      {model.availability === "live" ? (
        <ul className="drv-list" style={{ marginTop: "1rem" }} aria-label="Waitlist entries">
          {model.items.map((item) => (
            <li key={item.id}>
              <p style={{ margin: 0, fontWeight: 600 }}>
                Position {item.position} · {item.status}
              </p>
              <p className="drv-mono drv-muted" style={{ margin: "0.35rem 0 0" }}>
                {item.id}
              </p>
              <p className="drv-muted" style={{ margin: "0.35rem 0 0" }}>
                {item.stationId} · EVSE {item.evseId}
              </p>
              <p className="drv-muted" style={{ margin: "0.35rem 0 0" }}>
                {item.etaLabel}
              </p>
              <p className="drv-muted" style={{ margin: "0.35rem 0 0" }}>
                Expires {item.expiresAt}
              </p>
              <p className="drv-muted" style={{ margin: "0.35rem 0 0" }}>
                Guaranteed start claimed: {String(item.guaranteedStartClaimed)} · ETA uncertain:{" "}
                {String(item.etaUncertain)}
              </p>
            </li>
          ))}
        </ul>
      ) : null}
    </DriverShell>
  );
}
