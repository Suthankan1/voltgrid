import { PageHeader } from "@/components/shell/page-header";
import { Alert } from "@/components/ui/alert";
import { EmptyState } from "@/components/ui/empty-state";
import { MetricCard } from "@/components/ui/metric-card";
import type { RefundPresentationModel } from "@/lib/refund-model";

export interface RefundViewProps {
  model: RefundPresentationModel;
}

/**
 * PAY-06 refunds chrome — provider payout stays DISABLED.
 */
export function RefundView({ model }: RefundViewProps) {
  return (
    <div className="space-y-6">
      <PageHeader
        title="Refunds"
        description="Local refund request gates for the active organization. Provider payout and funds transfer stay withheld."
      />

      <Alert variant="info" announce="none" title="Payout gates">
        {model.gate.detail} Reported mode:{" "}
        <span className="font-mono text-[0.8125rem]">{model.gate.providerPayoutStatus}</span>.
        Provider payout: {String(model.gate.providerPayoutEnabled)}. Funds transfer:{" "}
        {String(model.gate.fundsTransferAllowed)}.
      </Alert>

      <section aria-label="Refund summary" className="grid gap-4 sm:grid-cols-2">
        <MetricCard
          label="Provider payout"
          value="Disabled"
          description="providerPayoutStatus stays DISABLED"
        />
        <MetricCard
          label="Receipt probe"
          value={model.requestCount}
          description={
            model.receiptId
              ? `OPERATOR_REFUND_RECEIPT_ID=${model.receiptId}`
              : "Set OPERATOR_REFUND_RECEIPT_ID to load refundRequests"
          }
        />
      </section>

      {model.availability === "unavailable" ? (
        <Alert variant="error" announce="assertive" title="Unable to load refund status">
          {model.errorMessage ?? "Refund status could not be loaded. Try again shortly."}
        </Alert>
      ) : null}

      {model.availability === "empty" ? (
        <EmptyState
          headingAs="h2"
          kind="empty"
          title="No refund requests"
          description="Station Service returned no refund requests for the probed receipt. Provider payout stays DISABLED."
        />
      ) : null}

      {model.availability === "live" && model.items.length > 0 ? (
        <section aria-label="Refund requests" className="space-y-3">
          <h2 className="font-sans text-[1rem] font-semibold leading-[1.5rem] text-[color:var(--vg-text-primary)]">
            Local refund requests
          </h2>
          <ul className="divide-y divide-[color:var(--vg-border)] border border-[color:var(--vg-border)] bg-[color:var(--vg-surface)]">
            {model.items.map(item => (
              <li key={item.id} className="px-4 py-4">
                <div className="flex flex-wrap items-baseline justify-between gap-2">
                  <p className="font-sans text-[0.9375rem] font-medium leading-[1.375rem] text-[color:var(--vg-text-primary)]">
                    {item.status} · {item.amountLabel}
                  </p>
                  <p className="font-sans text-[0.75rem] uppercase tracking-[0.04em] text-[color:var(--vg-text-secondary)]">
                    fundsTransferred={String(item.fundsTransferredHonest)}
                  </p>
                </div>
                <dl className="mt-2 flex flex-wrap gap-x-4 gap-y-1 font-sans text-[0.75rem] leading-[1.125rem] text-[color:var(--vg-text-secondary)]">
                  <div>
                    <dt className="inline">Refund ID: </dt>
                    <dd className="inline font-mono">{item.id}</dd>
                  </div>
                  <div>
                    <dt className="inline">Receipt: </dt>
                    <dd className="inline font-mono">{item.receiptId}</dd>
                  </div>
                  <div>
                    <dt className="inline">Station: </dt>
                    <dd className="inline font-mono">{item.stationId}</dd>
                  </div>
                  <div>
                    <dt className="inline">Transaction: </dt>
                    <dd className="inline font-mono">{item.transactionId}</dd>
                  </div>
                  <div>
                    <dt className="inline">Reason: </dt>
                    <dd className="inline font-mono">{item.reasonCode}</dd>
                  </div>
                  <div>
                    <dt className="inline">Payout claim: </dt>
                    <dd className="inline font-mono">
                      {item.providerPayoutStatus} / fundsClaim=
                      {String(item.fundsTransferredClaim)} (treated as false)
                    </dd>
                  </div>
                  <div>
                    <dt className="inline">Created: </dt>
                    <dd className="inline font-mono">{item.createdAt}</dd>
                  </div>
                </dl>
              </li>
            ))}
          </ul>
        </section>
      ) : null}

      {model.availability === "live" && model.items.length === 0 && !model.receiptId ? (
        <Alert variant="info" announce="none" title="Receipt probe">
          Set OPERATOR_REFUND_RECEIPT_ID to load refundRequests for a sandbox receipt. No
          provider payout chrome in this slice.
        </Alert>
      ) : null}
    </div>
  );
}
