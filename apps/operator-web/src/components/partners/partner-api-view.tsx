import { PageHeader } from "@/components/shell/page-header";
import { Alert } from "@/components/ui/alert";
import { EmptyState } from "@/components/ui/empty-state";
import { MetricCard } from "@/components/ui/metric-card";
import type { PartnerApiPresentationModel } from "@/lib/partner-api-model";

export interface PartnerApiViewProps {
  model: PartnerApiPresentationModel;
}

function formatLabel(value: string): string {
  return value.replaceAll("_", " ");
}

/**
 * INT-03 partner API chrome — live traffic and webhook delivery stay DISABLED.
 */
export function PartnerApiView({ model }: PartnerApiViewProps) {
  return (
    <div className="space-y-6">
      <PageHeader
        title="Partner API"
        description="Sandbox partner clients and webhook subscriptions. Live partner traffic and webhook delivery stay DISABLED."
      />

      <Alert variant="info" announce="none" title="Partner API gates">
        {model.gate.detail} Mode:{" "}
        <span className="font-mono text-[0.8125rem]">{model.gate.activationModeLabel}</span>.
      </Alert>

      <section aria-label="Partner API summary" className="grid gap-4 sm:grid-cols-2">
        <MetricCard
          label="Live partner traffic"
          value="Disabled"
          description="PartnerApiActivationMode stays DISABLED"
        />
        <MetricCard
          label="Sandbox registration"
          value={model.sandboxRegistrationAllowed ? "Allowed" : "Blocked"}
          description={
            model.maxQuotaPerMinute === null
              ? "Quota pending"
              : `Max ${model.maxQuotaPerMinute}/min`
          }
        />
      </section>

      {model.availability === "unavailable" ? (
        <Alert variant="error" announce="assertive" title="Unable to load partner API">
          {model.errorMessage ?? "Partner API status could not be loaded. Try again shortly."}
        </Alert>
      ) : null}

      {model.availability === "empty" ? (
        <EmptyState
          headingAs="h2"
          kind="empty"
          title="No sandbox partner clients"
          description="Station Service returned empty client and webhook lists. Live traffic stays DISABLED."
        />
      ) : null}

      {model.availability === "live" && model.clients.length > 0 ? (
        <section aria-label="Sandbox partner clients" className="space-y-3">
          <h2 className="font-sans text-[1rem] font-semibold leading-[1.5rem] text-[color:var(--vg-text-primary)]">
            Sandbox clients
          </h2>
          <ul className="divide-y divide-[color:var(--vg-border)] border border-[color:var(--vg-border)] bg-[color:var(--vg-surface)]">
            {model.clients.map((item) => (
              <li key={item.id} className="px-4 py-4">
                <div className="flex flex-wrap items-baseline justify-between gap-2">
                  <p className="font-sans text-[0.9375rem] font-medium leading-[1.375rem] text-[color:var(--vg-text-primary)]">
                    {item.clientKeyId}
                  </p>
                  <p className="font-sans text-[0.75rem] uppercase tracking-[0.04em] text-[color:var(--vg-text-secondary)]">
                    {formatLabel(item.status)}
                  </p>
                </div>
                <p className="mt-1 font-sans text-[0.875rem] leading-[1.375rem] text-[color:var(--vg-text-secondary)]">
                  {item.note}
                </p>
                <dl className="mt-2 flex flex-wrap gap-x-4 gap-y-1 font-sans text-[0.75rem] leading-[1.125rem] text-[color:var(--vg-text-secondary)]">
                  <div>
                    <dt className="inline">Scopes: </dt>
                    <dd className="inline font-mono">{item.scopes.join(", ") || "—"}</dd>
                  </div>
                  <div>
                    <dt className="inline">Quota/min: </dt>
                    <dd className="inline font-mono">{item.quotaPerMinute}</dd>
                  </div>
                  <div>
                    <dt className="inline">Created: </dt>
                    <dd className="inline font-mono">{item.createdAt}</dd>
                  </div>
                  {!item.liveClaimHonest ? (
                    <div>
                      <dt className="sr-only">Live traffic claim</dt>
                      <dd className="inline text-[color:var(--vg-warning)]">
                        Live traffic claim withheld (DISABLED)
                      </dd>
                    </div>
                  ) : null}
                </dl>
              </li>
            ))}
          </ul>
        </section>
      ) : null}

      {model.availability === "live" && model.webhooks.length > 0 ? (
        <section aria-label="Sandbox webhook subscriptions" className="space-y-3">
          <h2 className="font-sans text-[1rem] font-semibold leading-[1.5rem] text-[color:var(--vg-text-primary)]">
            Sandbox webhooks
          </h2>
          <ul className="divide-y divide-[color:var(--vg-border)] border border-[color:var(--vg-border)] bg-[color:var(--vg-surface)]">
            {model.webhooks.map((item) => (
              <li key={item.id} className="px-4 py-4">
                <div className="flex flex-wrap items-baseline justify-between gap-2">
                  <p className="font-sans text-[0.9375rem] font-medium leading-[1.375rem] text-[color:var(--vg-text-primary)]">
                    {item.targetUrl}
                  </p>
                  <p className="font-sans text-[0.75rem] uppercase tracking-[0.04em] text-[color:var(--vg-text-secondary)]">
                    {formatLabel(item.status)}
                  </p>
                </div>
                <p className="mt-1 font-sans text-[0.875rem] leading-[1.375rem] text-[color:var(--vg-text-secondary)]">
                  {item.note}
                </p>
                <dl className="mt-2 flex flex-wrap gap-x-4 gap-y-1 font-sans text-[0.75rem] leading-[1.125rem] text-[color:var(--vg-text-secondary)]">
                  <div>
                    <dt className="inline">Client: </dt>
                    <dd className="inline font-mono">{item.clientId}</dd>
                  </div>
                  <div>
                    <dt className="inline">Events: </dt>
                    <dd className="inline font-mono">{item.eventTypes.join(", ") || "—"}</dd>
                  </div>
                  <div>
                    <dt className="inline">Created: </dt>
                    <dd className="inline font-mono">{item.createdAt}</dd>
                  </div>
                  {!item.liveClaimHonest ? (
                    <div>
                      <dt className="sr-only">Live delivery claim</dt>
                      <dd className="inline text-[color:var(--vg-warning)]">
                        Live delivery claim withheld (DISABLED)
                      </dd>
                    </div>
                  ) : null}
                </dl>
              </li>
            ))}
          </ul>
        </section>
      ) : null}
    </div>
  );
}
