import { PageHeader } from "@/components/shell/page-header";
import { Alert } from "@/components/ui/alert";
import { EmptyState } from "@/components/ui/empty-state";
import { MetricCard } from "@/components/ui/metric-card";
import type { TariffPresentationModel } from "@/lib/tariff-model";

export interface TariffViewProps {
  model: TariffPresentationModel;
}

/**
 * PAY-01 tariff chrome — payment capture stays DISABLED.
 */
export function TariffView({ model }: TariffViewProps) {
  return (
    <div className="space-y-6">
      <PageHeader
        title="Tariffs"
        description="Versioned LKR tariff catalogue for the active organization. Payment capture stays disabled; published components stay immutable."
      />

      <Alert variant="info" announce="none" title="Capture gates">
        {model.gate.detail} Reported mode:{" "}
        <span className="font-mono text-[0.8125rem]">{model.gate.paymentCaptureMode}</span>.
        Payment capture: {String(model.gate.paymentCaptureEnabled)}. Component mutation:{" "}
        {String(model.gate.componentMutationAllowed)}.
      </Alert>

      <section aria-label="Tariff summary" className="grid gap-4 sm:grid-cols-2">
        <MetricCard
          label="Versions"
          value={model.versionCount}
          description={
            model.availability === "unavailable"
              ? "Tariff versions could not be loaded"
              : "Active-organization published tariff versions"
          }
        />
        <MetricCard
          label="Payment capture"
          value="Disabled"
          description="paymentCaptureEnabled stays false"
        />
      </section>

      {model.availability === "unavailable" ? (
        <Alert variant="error" announce="assertive" title="Unable to load tariffs">
          {model.errorMessage ?? "Tariff versions could not be loaded. Try again shortly."}
        </Alert>
      ) : null}

      {model.availability === "empty" ? (
        <EmptyState
          headingAs="h2"
          kind="empty"
          title="No tariff versions"
          description="Station Service returned no tariff versions for this organization. Payment capture stays DISABLED."
        />
      ) : null}

      {model.availability === "live" ? (
        <section aria-label="Tariff versions" className="space-y-3">
          <h2 className="font-sans text-[1rem] font-semibold leading-[1.5rem] text-[color:var(--vg-text-primary)]">
            Published versions
          </h2>
          <ul className="divide-y divide-[color:var(--vg-border)] border border-[color:var(--vg-border)] bg-[color:var(--vg-surface)]">
            {model.items.map(item => (
              <li key={item.id} className="px-4 py-4">
                <div className="flex flex-wrap items-baseline justify-between gap-2">
                  <p className="font-sans text-[0.9375rem] font-medium leading-[1.375rem] text-[color:var(--vg-text-primary)]">
                    {item.scope} v{item.version} · {item.status}
                  </p>
                  <p className="font-sans text-[0.75rem] uppercase tracking-[0.04em] text-[color:var(--vg-text-secondary)]">
                    {item.currency} · {item.componentCount} components
                  </p>
                </div>
                <dl className="mt-2 flex flex-wrap gap-x-4 gap-y-1 font-sans text-[0.75rem] leading-[1.125rem] text-[color:var(--vg-text-secondary)]">
                  <div>
                    <dt className="inline">Version ID: </dt>
                    <dd className="inline font-mono">{item.id}</dd>
                  </div>
                  <div>
                    <dt className="inline">Scope: </dt>
                    <dd className="inline font-mono">{item.scopeLabel}</dd>
                  </div>
                  <div>
                    <dt className="inline">Effective: </dt>
                    <dd className="inline font-mono">{item.effectiveLabel}</dd>
                  </div>
                  <div>
                    <dt className="inline">Components: </dt>
                    <dd className="inline font-mono">{item.componentSummary || "none"}</dd>
                  </div>
                </dl>
              </li>
            ))}
          </ul>
        </section>
      ) : null}
    </div>
  );
}
