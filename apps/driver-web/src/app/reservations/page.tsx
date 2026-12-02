import { PrivateDriverPage } from "@/components/private-driver-page";
import { DriverShell } from "@/components/driver-shell";
import { getDriverReservations } from "@/lib/reservation-api";
import { buildReservationChromeModel } from "@/lib/reservation-chrome";
import { getAuthHeaders, getSession } from "@/lib/auth";

export const dynamic = "force-dynamic";

export default async function ReservationsPage() {
  const session = await getSession();
  if (!session.isAuthenticated) return <PrivateDriverPage path="/reservations" title="Reservations" />;
  const organizationId = session.user?.activeOrganizationId ?? null;
  const authHeaders = await getAuthHeaders();
  const snapshot = await getDriverReservations({ organizationId, authHeaders });
  const model = buildReservationChromeModel(snapshot);

  return (
    <DriverShell activePath="/reservations">
      <h1 style={{ margin: "0 0 0.75rem", fontSize: "1.75rem", letterSpacing: "-0.02em" }}>
        {model.title}
      </h1>
      <p className="drv-muted" style={{ marginTop: 0 }}>
        Local booking holds only. Charger confirmation and payment capture stay gated.
      </p>

      <div className="drv-alert" style={{ marginTop: "1rem" }} role="status">
        <strong>Reservation gates</strong>
        {model.gateDetail} Charger confirmed: {String(model.chargerConfirmedEnabled)}. Payment
        capture: {String(model.paymentCaptureEnabled)}.
      </div>

      {model.availability === "unavailable" ? (
        <div className="drv-alert" style={{ marginTop: "1rem" }} role="alert">
          <strong>Unable to load reservations</strong>
          {model.message}
        </div>
      ) : null}

      {model.availability === "empty" ? (
        <section className="drv-panel" style={{ marginTop: "1rem" }} aria-label="Reservations">
          <h2 style={{ margin: "0 0 0.5rem", fontSize: "1rem" }}>{model.emptyTitle}</h2>
          <p className="drv-muted" style={{ margin: 0 }}>
            {model.emptyDescription}
          </p>
        </section>
      ) : null}

      {model.availability === "live" ? (
        <ul className="drv-list" style={{ marginTop: "1rem" }} aria-label="Driver reservations">
          {model.items.map((item) => (
            <li key={item.id}>
              <p style={{ margin: 0, fontWeight: 600 }}>
                {item.stationId} · EVSE {item.evseId} · {item.status}
              </p>
              <p className="drv-mono drv-muted" style={{ margin: "0.35rem 0 0" }}>
                {item.id}
              </p>
              <p className="drv-muted" style={{ margin: "0.35rem 0 0" }}>
                Window {item.windowLabel}
              </p>
              <p className="drv-muted" style={{ margin: "0.35rem 0 0" }}>
                Expires {item.expiresAt}
              </p>
              <p className="drv-muted" style={{ margin: "0.35rem 0 0" }}>
                {item.feeDisclosure}
              </p>
              <p className="drv-muted" style={{ margin: "0.35rem 0 0" }}>
                Charger confirmed claim: {String(item.chargerConfirmedClaim)} · capabilityOk{" "}
                {String(item.capabilityOk)}
              </p>
            </li>
          ))}
        </ul>
      ) : null}
    </DriverShell>
  );
}
