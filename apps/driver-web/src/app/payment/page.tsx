import { AuthGateBanner } from "@/components/auth-gate";
import { DriverShell } from "@/components/driver-shell";
import { getSession } from "@/lib/auth";
import { buildAuthGateModel } from "@/lib/driver-auth-chrome";
import { buildPaymentChromeModel } from "@/lib/driver-chrome-model";

export const dynamic = "force-dynamic";

export default async function PaymentPage() {
  const session = await getSession();
  const gate = buildAuthGateModel({
    requiresAuth: true,
    authenticated: session.isAuthenticated,
    routeLabel: "Payment",
    returnPath: "/payment",
  });
  const model = buildPaymentChromeModel();

  if (!session.isAuthenticated) {
    return (
      <DriverShell activePath="/payment">
        <h1 style={{ margin: "0 0 0.75rem", fontSize: "1.75rem", letterSpacing: "-0.02em" }}>
          {model.title}
        </h1>
        <AuthGateBanner model={gate} />
        <div className="drv-alert" style={{ marginTop: "1rem" }} role="status">
          <strong>Capture disabled</strong>
          {model.detail} Capture enabled: {String(model.captureEnabled)}.
        </div>
      </DriverShell>
    );
  }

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
