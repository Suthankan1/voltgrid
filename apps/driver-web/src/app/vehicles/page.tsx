import { PrivateDriverPage } from "@/components/private-driver-page";
import { DriverShell } from "@/components/driver-shell";
import { buildVehiclesChromeModel } from "@/lib/driver-chrome-model";
import { getDriverVehicles } from "@/lib/driver-vehicle-api";
import { getAuthHeaders, getSession } from "@/lib/auth";

export const dynamic = "force-dynamic";

export default async function VehiclesPage() {
  const session = await getSession();
  if (!session.isAuthenticated) return <PrivateDriverPage path="/vehicles" title="Vehicles" />;
  const organizationId = session.user?.activeOrganizationId ?? null;
  const authHeaders = await getAuthHeaders();
  const snapshot = await getDriverVehicles({ organizationId, authHeaders });
  const model = buildVehiclesChromeModel(snapshot);

  return (
    <DriverShell activePath="/vehicles">
      <h1 style={{ margin: "0 0 0.75rem", fontSize: "1.75rem", letterSpacing: "-0.02em" }}>
        {model.title}
      </h1>
      <p className="drv-muted" style={{ marginTop: 0 }}>
        USER_DECLARED vehicles only. Verified catalogue, charge curve, and arrival range claims
        stay gated.
      </p>

      <div className="drv-alert" style={{ marginTop: "1rem" }} role="status">
        <strong>Vehicle gates</strong>
        {model.detail} Catalogue {model.catalogueMode}. Verified catalogue:{" "}
        {String(model.verifiedCatalogueAllowed)}. Curve claim:{" "}
        {String(model.chargeCurveClaimAllowed)}. Range claim:{" "}
        {String(model.arrivalRangeClaimAllowed)}.
      </div>

      {model.availability === "unconfigured" || model.availability === "unavailable" ? (
        <div className="drv-alert" style={{ marginTop: "1rem" }} role="alert">
          <strong>Unable to load vehicles</strong>
          {model.message}
        </div>
      ) : null}

      {model.availability === "empty" ? (
        <section className="drv-panel" style={{ marginTop: "1rem" }}>
          <h2 style={{ margin: "0 0 0.5rem", fontSize: "1rem" }}>No vehicles yet</h2>
          <p className="drv-muted" style={{ margin: 0 }}>
            Station Service returned an empty driverVehicles list. Compatibility stays UNKNOWN when
            metadata is missing — never invent a connector or power type.
          </p>
        </section>
      ) : null}

      {model.availability === "live" ? (
        <ul className="drv-list" style={{ marginTop: "1rem" }} aria-label="Driver vehicles">
          {model.items.map(item => (
            <li key={item.id}>
              <p style={{ margin: 0, fontWeight: 600 }}>
                {item.displayName}
                {item.isDefault ? " · default" : ""}
              </p>
              <p className="drv-mono drv-muted" style={{ margin: "0.35rem 0 0" }}>
                {item.id}
              </p>
              <p className="drv-muted" style={{ margin: "0.35rem 0 0" }}>
                Connector {item.connectorStandard} · power {item.powerType}
              </p>
              <p className="drv-muted" style={{ margin: "0.35rem 0 0" }}>
                Source {item.attributeSource} · status {item.status}
              </p>
              <p className="drv-muted" style={{ margin: "0.35rem 0 0" }}>
                Charge curve / arrival range claims withheld (UNVERIFIED_ONLY).
              </p>
            </li>
          ))}
        </ul>
      ) : null}
    </DriverShell>
  );
}
