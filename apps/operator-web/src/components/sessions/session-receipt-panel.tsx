import { Alert } from "@/components/ui/alert";
import { EmptyState } from "@/components/ui/empty-state";
import type { SessionReceiptPresentationModel } from "@/lib/session-receipt-model";

export interface SessionReceiptPanelProps {
  model: SessionReceiptPresentationModel;
}

/**
 * PAY-05 operator session-receipt chrome — capture stays DISABLED.
 */
export function SessionReceiptPanel({ model }: SessionReceiptPanelProps) {
  return (
    <section aria-labelledby="session-receipt-title" className="space-y-4">
      <h2
        id="session-receipt-title"
        className="font-sans text-[1rem] font-semibold leading-[1.5rem] text-[color:var(--vg-text-primary)]"
      >
        Session receipt
      </h2>

      <Alert variant="info" announce="none" title="Receipt payment gates">
        {model.gate.detail} paymentCaptureEnabled=
        {String(model.gate.paymentCaptureEnabled)}; paidInvoiceClaim=
        {String(model.gate.paidInvoiceClaim)}.
      </Alert>

      {model.availability === "needs-receipt-id" ? (
        <EmptyState
          headingAs="h3"
          kind="empty"
          title="Receipt id required"
          description="Open this session with ?receiptId=… to load an immutable LKR session receipt. UNSETTLED/PENDING are estimate records; licensed payment capture stays DISABLED."
        />
      ) : null}

      {model.availability === "unavailable" ? (
        <Alert variant="error" announce="assertive" title="Unable to load session receipt">
          {model.errorMessage ?? "Session receipt could not be loaded."}
        </Alert>
      ) : null}

      {model.availability === "missing" ? (
        <EmptyState
          headingAs="h3"
          kind="empty"
          title="Receipt not found"
          description={
            model.errorMessage ??
            "Station Service did not return a session receipt for this receiptId. Licensed payment capture stays DISABLED."
          }
        />
      ) : null}

      {model.availability === "found" && model.receipt ? (
        <div className="space-y-3 border border-[color:var(--vg-border)] bg-[color:var(--vg-surface)] px-4 py-4">
          {!model.matchesSession ? (
            <Alert variant="warning" announce="none" title="Transaction mismatch">
              Loaded receipt transaction {model.receipt.transactionId} does not match
              this session. Presentation stays fail-closed (not a paid invoice).
            </Alert>
          ) : null}
          <dl className="flex flex-wrap gap-x-4 gap-y-1 font-sans text-[0.8125rem] leading-[1.25rem] text-[color:var(--vg-text-secondary)]">
            <div>
              <dt className="inline">Receipt: </dt>
              <dd className="inline font-mono">{model.receipt.receiptNumber}</dd>
            </div>
            <div>
              <dt className="inline">Payment status: </dt>
              <dd className="inline font-mono">{model.receipt.paymentStatus}</dd>
            </div>
            <div>
              <dt className="inline">Lifecycle: </dt>
              <dd className="inline font-mono">{model.receipt.lifecycleStatus}</dd>
            </div>
            <div>
              <dt className="inline">Total LKR: </dt>
              <dd className="inline font-mono">{model.receipt.totalLkr}</dd>
            </div>
            <div>
              <dt className="inline">Subtotal / tax: </dt>
              <dd className="inline font-mono">
                {model.receipt.subtotalLkr} / {model.receipt.taxTotalLkr}
              </dd>
            </div>
            <div>
              <dt className="inline">Currency: </dt>
              <dd className="inline font-mono">{model.receipt.currency}</dd>
            </div>
            <div>
              <dt className="inline">Estimate record: </dt>
              <dd className="inline font-mono">
                {String(model.gate.unsettledEstimate)}
              </dd>
            </div>
            <div>
              <dt className="inline">Paid invoice claim: </dt>
              <dd className="inline font-mono">
                {String(model.gate.paidInvoiceClaim)} (capture DISABLED)
              </dd>
            </div>
            <div>
              <dt className="inline">Created: </dt>
              <dd className="inline font-mono">{model.receipt.createdAt}</dd>
            </div>
          </dl>
        </div>
      ) : null}
    </section>
  );
}
