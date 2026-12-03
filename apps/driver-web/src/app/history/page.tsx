import Link from "next/link";
import { AuthGateBanner } from "@/components/auth-gate";
import { DriverShell } from "@/components/driver-shell";
import { SessionReceiptDownloadControls } from "@/components/history/session-receipt-download-controls";
import { getAuthHeaders, getSession } from "@/lib/auth";
import { buildAuthGateModel } from "@/lib/driver-auth-chrome";
import { buildHistoryChromeModel } from "@/lib/driver-chrome-model";
import { getDriverChargingHistory } from "@/lib/driver-history-api";

import { DriverPageLinks } from "@/components/driver-page-links";
import { driverPageIndex } from "@/lib/driver-page-index";

export const dynamic = "force-dynamic";

export default async function HistoryPage({ searchParams }: {
  searchParams: Promise<{ page?: string | string[] }>;
}) {
  const page = driverPageIndex((await searchParams).page);
  const session = await getSession();
  const gate = buildAuthGateModel({
    requiresAuth: true,
    authenticated: session.isAuthenticated,
    routeLabel: "History",
    returnPath: "/history",
  });

  if (!session.isAuthenticated) {
    return (
      <DriverShell activePath="/history">
        <h1 style={{ margin: "0 0 0.75rem", fontSize: "1.75rem", letterSpacing: "-0.02em" }}>
          History
        </h1>
        <p className="drv-muted" style={{ marginTop: 0 }}>
          Your charging history. Export and paid-invoice claims stay gated.
        </p>
        <AuthGateBanner model={gate} />
      </DriverShell>
    );
  }

  const organizationId = session.user?.activeOrganizationId ?? null;
  const snapshot = await getDriverChargingHistory({
    organizationId,
    page,
    authHeaders: await getAuthHeaders(),
  });
  const model = buildHistoryChromeModel(snapshot);

  return (
    <DriverShell activePath="/history">
      <h1 style={{ margin: "0 0 0.75rem", fontSize: "1.75rem", letterSpacing: "-0.02em" }}>
        {model.title}
      </h1>
      <p className="drv-muted" style={{ marginTop: 0 }}>
        Your charging history. Export and paid-invoice claims stay gated. Session receipt
        downloads label UNSETTLED/PENDING as estimate records — not a paid invoice.
      </p>

      <div className="drv-alert" style={{ marginTop: "1rem" }} role="status">
        <strong>History gates</strong>
        {model.gateDetail} Export allowed: {String(model.exportAllowed)}. Payment capture
        DISABLED.
      </div>

      {model.availability === "unavailable" ? (
        <div className="drv-alert" style={{ marginTop: "1rem" }} role="alert">
          <strong>Unable to load history</strong>
          {model.message}
        </div>
      ) : null}

      {model.availability === "empty" ? (
        <section className="drv-panel" style={{ marginTop: "1rem" }}>
          <h2 style={{ margin: "0 0 0.5rem", fontSize: "1rem" }}>No sessions yet</h2>
          <p className="drv-muted" style={{ margin: 0 }}>
            Station Service returned an empty history page for this subject. Missing receipts stay
            missing — totals are never invented.
          </p>
        </section>
      ) : null}

      {model.availability === "live" ? (
        <ul className="drv-list" style={{ marginTop: "1rem" }} aria-label="Charging history">
          {model.items.map(item => (
            <li key={`${item.stationId}:${item.transactionId}`}>
              <p style={{ margin: 0, fontWeight: 600 }}>
                {item.stationId} · {item.lifecycleStatus}
              </p>
              <p className="drv-mono drv-muted" style={{ margin: "0.35rem 0 0" }}>
                <Link className="drv-button" href={{ pathname: "/session", query: {
                  stationId: item.stationId, transactionId: item.transactionId,
                } }}>View session {item.transactionId}</Link>
              </p>
              <p className="drv-muted" style={{ margin: "0.35rem 0 0" }}>
                Support ref {item.supportReference} · <Link href="/support">Get support</Link>
              </p>
              <p className="drv-muted" style={{ margin: "0.35rem 0 0" }}>
                {item.paymentLabel}
              </p>
              {item.startedAt ? (
                <p className="drv-mono drv-muted" style={{ margin: "0.35rem 0 0" }}>
                  Started {item.startedAt}
                </p>
              ) : null}
              <SessionReceiptDownloadControls
                organizationId={item.organizationId}
                receiptId={item.receiptId}
                receiptNumber={item.receiptNumber}
                missingReceipt={item.missingReceipt}
                canDownload={item.canDownloadReceipt}
                withholdReason={item.downloadWithholdReason}
              />
            </li>
          ))}
        </ul>
      ) : null}
      {snapshot.state === "live" && (
        <DriverPageLinks path="/history" page={snapshot.page} hasNext={snapshot.hasNext} />
      )}
    </DriverShell>
  );
}
