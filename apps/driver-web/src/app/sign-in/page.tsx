import Link from "next/link";
import { DriverShell } from "@/components/driver-shell";
import { getSession, isOidcConfigured } from "@/lib/auth";
import { buildSignInChromeModel } from "@/lib/driver-auth-chrome";

export const dynamic = "force-dynamic";

export default async function SignInPage({
  searchParams,
}: {
  searchParams?: Promise<{ returnTo?: string }>;
}) {
  const params = searchParams ? await searchParams : {};
  const session = await getSession();
  const model = buildSignInChromeModel({
    oidcConfigured: isOidcConfigured(),
    authenticated: session.isAuthenticated,
    displayName: session.user?.name ?? session.user?.email ?? null,
    returnPath: params.returnTo ?? null,
  });

  return (
    <DriverShell activePath="/sign-in">
      <h1 style={{ margin: "0 0 0.75rem", fontSize: "1.75rem", letterSpacing: "-0.02em" }}>
        {model.title}
      </h1>
      <p className="drv-muted" style={{ marginTop: 0 }}>
        {model.detail}
      </p>

      {model.availability === "signed-in" ? (
        <section className="drv-panel" style={{ marginTop: "1rem" }}>
          <h2 style={{ margin: "0 0 0.5rem", fontSize: "1rem" }}>{model.headline}</h2>
          <p className="drv-muted" style={{ margin: "0 0 1rem" }}>
            Signed in as {model.signedInAs}.
          </p>
          <div style={{ display: "flex", gap: "0.75rem", flexWrap: "wrap" }}>
            <Link className="drv-button" href={model.returnPath}>
              Back to app
            </Link>
            <form action="/api/auth/logout" method="post">
              <button className="drv-button drv-button-secondary" type="submit">
                Sign out
              </button>
            </form>
          </div>
        </section>
      ) : null}

      {model.availability === "unavailable" ? (
        <div className="drv-alert" style={{ marginTop: "1rem" }} role="alert">
          <strong>{model.headline}</strong>
          {model.detail}
        </div>
      ) : null}

      {model.availability === "ready" ? (
        <section className="drv-panel" style={{ marginTop: "1rem" }}>
          <h2 style={{ margin: "0 0 0.5rem", fontSize: "1rem" }}>{model.headline}</h2>
          <p className="drv-muted" style={{ margin: "0 0 1rem" }}>
            {model.detail}
          </p>
          <form action="/api/auth/login" method="get">
            <input type="hidden" name="returnTo" value={model.returnPath} />
            <button className="drv-button" type="submit" disabled={!model.continueAllowed}>
              Continue to sign in
            </button>
          </form>
        </section>
      ) : null}
    </DriverShell>
  );
}
