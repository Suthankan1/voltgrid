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
        <Link
          className="drv-muted"
          href="/vehicles"
          aria-current={activePath === "/vehicles" ? "page" : undefined}
          style={{ fontWeight: 600 }}
        >
          Vehicles
        </Link>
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
