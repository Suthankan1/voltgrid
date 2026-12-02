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
        <details className="drv-more">
          <summary className="drv-button">More destinations</summary>
          <nav aria-label="More destinations">
            {[
              ["/accessibility", "Accessibility"],
              ["/language", "Language"],
              ["/micromobility", "Micromobility"],
              ["/payment", "Payment"],
              ["/reservations", "Reservations"],
              ["/route", "Route"],
              ["/vehicles", "Vehicles"],
              ["/waitlist", "Waitlist"],
              ["/sign-in", "Sign in"],
            ].map(([href, label]) => (
              <Link key={href} href={href} aria-current={activePath === href ? "page" : undefined}>
                {label}
              </Link>
            ))}
          </nav>
        </details>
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
