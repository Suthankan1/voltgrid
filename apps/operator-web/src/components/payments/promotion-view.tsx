import { PageHeader } from "@/components/shell/page-header";
import { Alert } from "@/components/ui/alert";
import { EmptyState } from "@/components/ui/empty-state";
import { MetricCard } from "@/components/ui/metric-card";
import type { PromotionPresentationModel } from "@/lib/promotion-model";

export interface PromotionViewProps {
  model: PromotionPresentationModel;
}

/**
 * PAY-07 promotions chrome — live session application stays DISABLED.
 */
export function PromotionView({ model }: PromotionViewProps) {
  return (
    <div className="space-y-6">
      <PageHeader
        title="Promotions"
        description="Review sandbox promotion rules. Live session application stays disabled; historic bills stay immutable."
      />

      <Alert variant="info" announce="none" title="Application gates">
        {model.gate.detail} Reported mode:{" "}
        <span className="font-mono text-[0.8125rem]">{model.gate.applicationMode}</span>.
        Live apply: {String(model.gate.liveApplicationAllowed)}. Historic mutation:{" "}
        {String(model.gate.historicBillMutationAllowed)}. Sandbox publish:{" "}
        {String(model.gate.sandboxPublishAllowed)}.
      </Alert>

      <section aria-label="Promotion summary" className="grid gap-4 sm:grid-cols-2">
        <MetricCard
          label="Rules"
          value={model.ruleCount}
          description={
            model.availability === "unavailable"
              ? "Promotion rules could not be loaded"
              : "Active-organization sandbox promotion rules"
          }
        />
        <MetricCard
          label="Live session application"
          value="Disabled"
          description="PromotionApplicationMode stays DISABLED"
        />
      </section>

      {model.availability === "unavailable" ? (
        <Alert variant="error" announce="assertive" title="Unable to load promotions">
          {model.errorMessage ?? "Promotion data could not be loaded. Try again shortly."}
        </Alert>
      ) : null}

      {model.availability === "empty" ? (
        <EmptyState
          headingAs="h2"
          kind="empty"
          title="No promotion rules"
          description="Station Service returned no sandbox promotion rules for this organization. Live session application stays DISABLED."
        />
      ) : null}

      {model.availability === "live" ? (
        <section aria-label="Promotion rules" className="space-y-3">
          <h2 className="font-sans text-[1rem] font-semibold leading-[1.5rem] text-[color:var(--vg-text-primary)]">
            Sandbox rules
          </h2>
          <ul className="divide-y divide-[color:var(--vg-border)] border border-[color:var(--vg-border)] bg-[color:var(--vg-surface)]">
            {model.items.map(item => (
              <li key={item.id} className="px-4 py-4">
                <div className="flex flex-wrap items-baseline justify-between gap-2">
                  <p className="font-sans text-[0.9375rem] font-medium leading-[1.375rem] text-[color:var(--vg-text-primary)]">
                    {item.kind} · {item.status}
                  </p>
                  <p className="font-sans text-[0.75rem] uppercase tracking-[0.04em] text-[color:var(--vg-text-secondary)]">
                    liveAuthorized={String(item.liveApplicationAuthorizedHonest)}
                    {item.disclosureOk ? "" : " · missing disclosure"}
                  </p>
                </div>
                <p className="mt-1 font-sans text-[0.875rem] leading-[1.375rem] text-[color:var(--vg-text-secondary)]">
                  {item.disclosureText}
                </p>
                <dl className="mt-2 flex flex-wrap gap-x-4 gap-y-1 font-sans text-[0.75rem] leading-[1.125rem] text-[color:var(--vg-text-secondary)]">
                  <div>
                    <dt className="inline">Rule ID: </dt>
                    <dd className="inline font-mono">{item.id}</dd>
                  </div>
                  <div>
                    <dt className="inline">Scope: </dt>
                    <dd className="inline font-mono">{item.siteLabel}</dd>
                  </div>
                  {item.percentOff ? (
                    <div>
                      <dt className="inline">Percent off: </dt>
                      <dd className="inline font-mono">{item.percentOff}</dd>
                    </div>
                  ) : null}
                  <div>
                    <dt className="inline">Effective: </dt>
                    <dd className="inline font-mono">{item.effectiveLabel}</dd>
                  </div>
                  <div>
                    <dt className="inline">Live claim: </dt>
                    <dd className="inline font-mono">
                      {String(item.liveApplicationAuthorizedClaim)} (treated as false)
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
    </div>
  );
}
