import { DriverShell } from "@/components/driver-shell";
import { getMicromobilityStatus } from "@/lib/micromobility-api";
import { buildMicromobilityChromeModel } from "@/lib/micromobility-chrome";
import { getAuthHeaders, getSession } from "@/lib/auth";

export const dynamic = "force-dynamic";

export default async function MicromobilityPage() {
  const session = await getSession();
  const organizationId = session.user?.activeOrganizationId ?? null;
  const authHeaders = await getAuthHeaders();
  const snapshot = await getMicromobilityStatus({ organizationId, authHeaders });
  const model = buildMicromobilityChromeModel(snapshot);

  return (
    <DriverShell activePath="/micromobility">
      <h1 style={{ margin: "0 0 0.75rem", fontSize: "1.75rem", letterSpacing: "-0.02em" }}>
        {model.title}
      </h1>
      <p className="drv-muted" style={{ marginTop: 0 }}>
        Two- and three-wheeler profiles. Battery swap stays gated; no passenger-car assumptions.
      </p>

      <div className="drv-alert" style={{ marginTop: "1rem" }} role="status">
        <strong>Micromobility gates</strong>
        {model.gateDetail} Battery swap: {String(model.batterySwapAllowed)}. Swap claimed:{" "}
        {String(model.batterySwapClaimed)}. Profile registration:{" "}
        {String(model.profileRegistrationAllowed)}.
      </div>

      {model.availability === "unavailable" ? (
        <div className="drv-alert" style={{ marginTop: "1rem" }} role="alert">
          <strong>Unable to load micromobility status</strong>
          {model.message}
        </div>
      ) : null}

      {model.availability === "live" ? (
        <section className="drv-panel" style={{ marginTop: "1rem" }} aria-label="Micromobility classes">
          <h2 style={{ margin: "0 0 0.5rem", fontSize: "1rem" }}>Supported vehicle classes</h2>
          <ul className="drv-list" style={{ marginTop: "0.75rem" }}>
            {model.vehicleClasses.map((vehicleClass) => (
              <li key={vehicleClass}>
                <p style={{ margin: 0, fontWeight: 600 }}>{vehicleClass.replaceAll("_", " ")}</p>
                <p className="drv-muted" style={{ margin: "0.35rem 0 0" }}>
                  Battery swap {model.batterySwapMode}. Compatibility never invents passenger-car
                  connectors.
                </p>
              </li>
            ))}
          </ul>
        </section>
      ) : null}
    </DriverShell>
  );
}
