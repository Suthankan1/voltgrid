import { DriverShell } from "@/components/driver-shell";
import { getDriverVehicles } from "@/lib/vehicle-api";
import { buildVehicleProfileChromeModel } from "@/lib/vehicle-profile-chrome";

export const dynamic = "force-dynamic";

export default async function VehiclesPage() {
  const organizationId = process.env.DRIVER_ORGANIZATION_ID ?? null;
  const snapshot = await getDriverVehicles({ organizationId });
  const model = buildVehicleProfileChromeModel(snapshot);

  return (
    <DriverShell activePath="/vehicles">
      <h1 style={{ margin: "0 0 0.75rem", fontSize: "1.75rem", letterSpacing: "-0.02em" }}>
        {model.title}
      </h1>
      <p className="drv-muted" style={{ marginTop: 0 }}>
        User-declared vehicle profiles for compatibility checks. Verified catalogue and
        charge/range claims stay gated.
      </p>

      <div className="drv-alert" style={{ marginTop: "1rem" }} role="status">
        <strong>Vehicle gates</strong>
        {model.gateDetail} Verified catalogue: {String(model.verifiedCatalogueAllowed)}.
        Charge curve: {String(model.chargeCurveClaimAllowed)}. Arrival range:{" "}
        {String(model.arrivalRangeClaimAllowed)}.
      </div>

      {model.availability === "unavailable" ? (
        <div className="drv-alert" style={{ marginTop: "1rem" }} role="alert">
          <strong>Unable to load vehicles</strong>
          {model.message}
        </div>
      ) : null}

      {model.availability === "empty" ? (
        <section className="drv-panel" style={{ marginTop: "1rem" }} aria-label="Vehicle profile">
          <h2 style={{ margin: "0 0 0.5rem", fontSize: "1rem" }}>{model.emptyTitle}</h2>
          <p className="drv-muted" style={{ margin: 0 }}>
            {model.emptyDescription}
          </p>
        </section>
      ) : null}

      {model.availability === "live" ? (
        <ul className="drv-list" style={{ marginTop: "1rem" }} aria-label="Driver vehicles">
          {model.items.map((item) => (
            <li key={item.id}>
              <p style={{ margin: 0, fontWeight: 600 }}>
                {item.displayName}
                {item.isDefault ? " · default" : ""}
              </p>
              <p className="drv-mono drv-muted" style={{ margin: "0.35rem 0 0" }}>
                {item.id}
              </p>
              <p className="drv-muted" style={{ margin: "0.35rem 0 0" }}>
                Connector {item.connectorStandard} · Power {item.powerType}
              </p>
              <p className="drv-muted" style={{ margin: "0.35rem 0 0" }}>
                Source {item.attributeSource} · {item.status}
              </p>
            </li>
          ))}
        </ul>
      ) : null}
    </DriverShell>
  );
}
