import Link from "next/link";
import type { ReactNode } from "react";
import { driverPrimaryChromeNav } from "@/lib/driver-chrome-model";

export function DriverShell({
  activePath,
  children,
}: {
  activePath: string;
  children: ReactNode;
}) {
  const nav = driverPrimaryChromeNav();

  return (
    <div className="drv-shell">
      <a className="skip-link" href="#main-content">
        Skip to content
      </a>
      <header className="drv-nav">
        <div>
          <p className="drv-brand">VoltGrid</p>
          <p className="drv-muted">Driver</p>
        </div>
        <div style={{ display: "flex", gap: "0.75rem", alignItems: "center" }}>
          <Link
            className="drv-muted"
            href="/accessibility"
            aria-current={activePath === "/accessibility" ? "page" : undefined}
            style={{ fontWeight: 600 }}
          >
            Accessibility
          </Link>
          <Link
            className="drv-muted"
            href="/waitlist"
            aria-current={activePath === "/waitlist" ? "page" : undefined}
            style={{ fontWeight: 600 }}
          >
            Waitlist
          </Link>
          <Link
            className="drv-muted"
            href="/route"
            aria-current={activePath === "/route" ? "page" : undefined}
            style={{ fontWeight: 600 }}
          >
            Route
          </Link>
          <Link
            className="drv-muted"
            href="/language"
            aria-current={activePath === "/language" ? "page" : undefined}
            style={{ fontWeight: 600 }}
          >
            Language
          </Link>
          <Link
            className="drv-muted"
            href="/reservations"
            aria-current={activePath === "/reservations" ? "page" : undefined}
            style={{ fontWeight: 600 }}
          >
            Reservations
          </Link>
          <Link
            className="drv-muted"
            href="/micromobility"
            aria-current={activePath === "/micromobility" ? "page" : undefined}
            style={{ fontWeight: 600 }}
          >
            Micromobility
          </Link>
          <Link
            className="drv-muted"
            href="/sign-in"
            aria-current={activePath === "/sign-in" ? "page" : undefined}
            style={{ fontWeight: 600 }}
          >
            Sign in
          </Link>
        </div>
      </header>
      <main id="main-content" className="drv-main">
        {children}
      </main>
      <nav className="drv-tabbar" aria-label="Primary">
        {nav.map((item) => {
          const current =
            activePath === item.href ||
            (item.href !== "/discover" && activePath.startsWith(item.href));
          return (
            <Link
              key={item.id}
              href={item.href}
              className="drv-tab"
              aria-current={current ? "page" : undefined}
            >
              <span>{item.label}</span>
            </Link>
          );
        })}
      </nav>
    </div>
  );
}
