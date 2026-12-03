import { randomUUID } from "node:crypto";
import { AuthGateBanner } from "@/components/auth-gate";
import { DriverShell } from "@/components/driver-shell";
import { getSession } from "@/lib/auth";
import { buildAuthGateModel } from "@/lib/driver-auth-chrome";
import { ComplaintForms } from "./complaint-forms";

export const dynamic = "force-dynamic";

export default async function SupportPage() {
  const session = await getSession();
  const authGate = buildAuthGateModel({
    requiresAuth: true, authenticated: session.isAuthenticated, routeLabel: "Complaint intake", returnPath: "/support",
  });
  const configured = Boolean(process.env.OPERATIONS_GRAPHQL_URL?.trim());
  return (
    <DriverShell activePath="/support">
      <h1>Support</h1>
      <p className="drv-muted">
        Include a charging history support reference in your description when it applies.
      </p>
      <AuthGateBanner model={authGate} />
      {session.isAuthenticated && !configured ? (
        <p role="alert">Online complaint intake is unavailable.</p>
      ) : null}
      {session.isAuthenticated && configured ? <ComplaintForms idempotencyKey={randomUUID()} /> : null}
    </DriverShell>
  );
}
