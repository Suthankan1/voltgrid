import { DriverShell } from "@/components/driver-shell";
import { buildDiscoverChromeModel } from "@/lib/driver-chrome-model";
import { getDriverShellStatus } from "@/lib/driver-shell-status-api";

export const dynamic = "force-dynamic";

export default async function DiscoverPage() {
  const organizationId = process.env.DRIVER_ORGANIZATION_ID ?? null;
  const shell = await getDriverShellStatus(organizationId);
  const model = buildDiscoverChromeModel(shell);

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
        allowed: {String(model.liveRemoteAllowed)}.
      </div>

      <section className="drv-panel" style={{ marginTop: "1rem" }} aria-label="Discovery results">
        <h2 style={{ margin: "0 0 0.5rem", fontSize: "1rem" }}>{model.emptyTitle}</h2>
        <p className="drv-muted" style={{ margin: 0 }}>
          {model.emptyDescription}
        </p>
      </section>
    </DriverShell>
  );
}
