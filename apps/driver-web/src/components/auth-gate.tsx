import Link from "next/link";
import type { DriverAuthGateModel } from "@/lib/driver-auth-chrome";

export function AuthGateBanner({ model }: { model: DriverAuthGateModel }) {
  if (!model.requiresAuth || model.authenticated) return null;
  return (
    <section className="drv-panel" style={{ marginTop: "1rem" }} role="status">
      <h2 style={{ margin: "0 0 0.5rem", fontSize: "1rem" }}>{model.title}</h2>
      <p className="drv-muted" style={{ margin: "0 0 1rem" }}>
        {model.detail}
      </p>
      <Link className="drv-button" href={model.signInHref}>
        Continue to sign in
      </Link>
    </section>
  );
}
