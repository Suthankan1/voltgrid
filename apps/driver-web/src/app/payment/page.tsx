import { DriverShell } from "@/components/driver-shell";
import { buildPaymentChromeModel } from "@/lib/driver-chrome-model";

export default function PaymentPage() {
  const model = buildPaymentChromeModel();

  return (
    <DriverShell activePath="/payment">
      <h1 style={{ margin: "0 0 0.75rem", fontSize: "1.75rem", letterSpacing: "-0.02em" }}>
        {model.title}
      </h1>
      <div className="drv-alert" style={{ marginTop: "1rem" }} role="status">
        <strong>Capture disabled</strong>
        {model.detail} Capture enabled: {String(model.captureEnabled)}.
      </div>
    </DriverShell>
  );
}
