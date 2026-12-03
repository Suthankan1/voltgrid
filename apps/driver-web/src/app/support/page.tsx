import { DriverShell } from "@/components/driver-shell";

export default function SupportPage() {
  return (
    <DriverShell activePath="/support">
      <h1 style={{ margin: "0 0 0.75rem", fontSize: "1.75rem", letterSpacing: "-0.02em" }}>
        Support
      </h1>
      <p className="drv-muted" style={{ marginTop: 0 }}>
        Find the reference to share when contacting your charging operator.
      </p>
      <section className="drv-panel" style={{ marginTop: "1rem" }}>
        <h2 style={{ margin: "0 0 0.5rem", fontSize: "1rem" }}>Complaint intake</h2>
        <p className="drv-muted" style={{ margin: 0 }}>
          Use history support references when contacting operators. Paid SMS/email/push stay
          DISABLED until counsel-approved messaging lands.
        </p>
      </section>
    </DriverShell>
  );
}
