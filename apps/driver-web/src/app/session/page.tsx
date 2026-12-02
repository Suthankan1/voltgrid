import { DriverShell } from "@/components/driver-shell";
import { buildSessionChromeModel } from "@/lib/driver-chrome-model";
import { getDriverShellStatus } from "@/lib/driver-shell-status-api";

export const dynamic = "force-dynamic";

export default async function SessionPage() {
  const organizationId = process.env.DRIVER_ORGANIZATION_ID ?? null;
  const shell = await getDriverShellStatus(organizationId);
  const model = buildSessionChromeModel(shell);

  return (
    <DriverShell activePath="/session">
      <h1 style={{ margin: "0 0 0.75rem", fontSize: "1.75rem", letterSpacing: "-0.02em" }}>
        {model.title}
      </h1>
      <p className="drv-muted" style={{ marginTop: 0 }}>
        Observe session status without live remote start or stop.
      </p>

      <div className="drv-alert" style={{ marginTop: "1rem" }} role="status">
        <strong>Live actions disabled</strong>
        {model.detail} Live actions allowed: {String(model.liveActionsAllowed)}.
      </div>

      <section className="drv-panel" style={{ marginTop: "1rem" }}>
        <h2 style={{ margin: "0 0 0.5rem", fontSize: "1rem" }}>No active session chrome</h2>
        <p className="drv-muted" style={{ margin: 0 }}>
          Live session meter and stop controls stay withheld while liveRemoteStartStop is DISABLED.
        </p>
      </section>
    </DriverShell>
  );
}
