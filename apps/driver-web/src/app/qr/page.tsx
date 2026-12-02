import { DriverShell } from "@/components/driver-shell";

export default function QrPage() {
  return (
    <DriverShell activePath="/qr">
      <h1 style={{ margin: "0 0 0.75rem", fontSize: "1.75rem", letterSpacing: "-0.02em" }}>
        QR
      </h1>
      <p className="drv-muted" style={{ marginTop: 0 }}>
        Scan a charger QR without enabling live remote start.
      </p>
      <section className="drv-panel" style={{ marginTop: "1rem" }}>
        <h2 style={{ margin: "0 0 0.5rem", fontSize: "1rem" }}>Scanner deferred</h2>
        <p className="drv-muted" style={{ margin: 0 }}>
          Camera QR capture can land later. Remote start from a scanned ID stays DISABLED.
        </p>
      </section>
    </DriverShell>
  );
}
