import { AuthGateBanner } from "./auth-gate";
import { DriverShell } from "./driver-shell";
import { buildAuthGateModel } from "@/lib/driver-auth-chrome";

export function PrivateDriverPage({ path, title }: { path: string; title: string }) {
  const gate = buildAuthGateModel({
    requiresAuth: true,
    authenticated: false,
    routeLabel: title,
    returnPath: path,
  });
  return (
    <DriverShell activePath={path}>
      <h1>{title}</h1>
      <AuthGateBanner model={gate} />
    </DriverShell>
  );
}
