import Link from "next/link";
import { DriverShell } from "@/components/driver-shell";
import { getAuthHeaders, getSession } from "@/lib/auth";
import { buildDiscoverChromeModel } from "@/lib/driver-chrome-model";
import { getDiscoverSites } from "@/lib/discovery-api";
import { getDriverShellStatus } from "@/lib/driver-shell-status-api";
import { getDriverVehicles } from "@/lib/driver-vehicle-api";
import { evaluateCompatibility } from "@/lib/vehicle-compatibility-policy";

import { DriverPageLinks } from "@/components/driver-page-links";
import { driverPageIndex } from "@/lib/driver-page-index";

export const dynamic = "force-dynamic";

export default async function DiscoverPage({ searchParams }: {
  searchParams: Promise<{ page?: string | string[] }>;
}) {
  const page = driverPageIndex((await searchParams).page);
  const session = await getSession();
  const organizationId = session.user?.activeOrganizationId ?? null;
  const authHeaders = await getAuthHeaders();
  const [shell, discovery, vehicles] = await Promise.all([
    getDriverShellStatus(organizationId, authHeaders),
    getDiscoverSites({ organizationId, authHeaders, page }),
    getDriverVehicles({ organizationId, authHeaders }),
  ]);
  const model = buildDiscoverChromeModel(shell, discovery);
  const vehicle = vehicles.state === "live" ? vehicles.vehicles.find(item => item.isDefault) : undefined;
  const vehiclePowerType = vehicle?.powerType === "AC" || vehicle?.powerType === "DC" ? vehicle.powerType : null;

  return (
    <DriverShell activePath="/discover">
      <h1 style={{ margin: "0 0 0.75rem", fontSize: "1.75rem", letterSpacing: "-0.02em" }}>
        {model.title}
      </h1>
      <p className="drv-muted" style={{ marginTop: 0 }}>
        Find chargers as a list. Map tiles and live start stay gated.
      </p>

      <div className="drv-alert" style={{ marginTop: "1rem" }} role="status">
        <strong>Shell gates</strong>
        {model.gateDetail} Map tiles allowed: {String(model.mapTilesAllowed)}. Live remote
        allowed: {String(model.liveRemoteAllowed)}. Definitive free:{" "}
        {model.definitiveFreeCount}.
      </div>

      {model.availability === "unavailable" ? (
        <div className="drv-alert" style={{ marginTop: "1rem" }} role="alert">
          <strong>Unable to load discovery</strong>
          {model.message}
        </div>
      ) : null}

      {model.availability === "empty" ? (
        <section className="drv-panel" style={{ marginTop: "1rem" }} aria-label="Discovery results">
          <h2 style={{ margin: "0 0 0.5rem", fontSize: "1rem" }}>{model.emptyTitle}</h2>
          <p className="drv-muted" style={{ margin: 0 }}>
            {model.emptyDescription}
          </p>
        </section>
      ) : null}

      {model.availability === "live" ? (
        <ul className="drv-list" style={{ marginTop: "1rem" }} aria-label="Discovered sites">
          {model.items.map((item) => (
            <li key={item.siteId}>
              <p style={{ margin: 0, fontWeight: 600 }}>{item.name}</p>
              <p className="drv-mono drv-muted" style={{ margin: "0.35rem 0 0" }}>
                {item.siteId}
              </p>
              <p className="drv-muted" style={{ margin: "0.35rem 0 0" }}>
                Availability {item.availability}
                {item.definitiveFree ? " · definitive free" : " · not definitive free"}
              </p>
              <p className="drv-muted" style={{ margin: "0.35rem 0 0" }}>
                Accessibility {item.accessibilityStatus} · {item.connectorCount} connector
                {item.connectorCount === 1 ? "" : "s"}
              </p>
              {item.connectors.map(connector => {
                const { stationId, evseId, connectorId } = connector;
                if (!stationId || !evseId || !connectorId) return null;
                const evsePowerType = connector.powerType === "AC" || connector.powerType === "DC" ? connector.powerType : null;
                const compatibility = evaluateCompatibility({
                  vehicleConnectorStandard: vehicle?.connectorStandard,
                  vehiclePowerType,
                  evseConnectorStandard: connector.connectorStandard,
                  evsePowerType,
                });
                const target = { stationId, evseId };
                return (
                  <div key={`${stationId}:${evseId}:${connectorId}`} style={{ marginTop: "0.75rem" }}>
                    <p className="drv-muted">
                      Charger {stationId}, EVSE {evseId}, connector {connectorId} · {connector.connectorStandard ?? "Standard unknown"}
                      {" · "}{connector.statusFreshness ?? "Freshness unknown"}
                    </p>
                    <p className="drv-muted">
                      {vehicle ? `Compatibility with ${vehicle.displayName}: ${compatibility}` : "Compatibility unknown. Set a default vehicle to compare."}
                    </p>
                    <div className="drv-download-actions">
                      <Link className="drv-button" href={{ pathname: "/quote", query: target }}>Tariff estimate</Link>
                      <Link className="drv-button drv-button-secondary" href={{ pathname: "/waitlist", query: target }}>EVSE waitlist</Link>
                    </div>
                  </div>
                );
              })}
              {item.latitude !== null && item.longitude !== null ? (
                <p className="drv-mono drv-muted" style={{ margin: "0.35rem 0 0" }}>
                  Catalog {item.latitude}, {item.longitude} (list only — map tiles DISABLED)
                </p>
              ) : (
                <p className="drv-muted" style={{ margin: "0.35rem 0 0" }}>
                  Coordinates unknown
                </p>
              )}
            </li>
          ))}
        </ul>
      ) : null}
      {discovery.state === "live" && (
        <DriverPageLinks path="/discover" page={discovery.page} hasNext={discovery.hasNext} />
      )}
    </DriverShell>
  );
}
