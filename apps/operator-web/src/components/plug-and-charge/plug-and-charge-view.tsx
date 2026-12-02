import { PageHeader } from "@/components/shell/page-header";
import { Alert } from "@/components/ui/alert";
import { EmptyState } from "@/components/ui/empty-state";
import { MetricCard } from "@/components/ui/metric-card";
import type { PlugAndChargePresentationModel } from "@/lib/plug-and-charge-model";

export interface PlugAndChargeViewProps {
  model: PlugAndChargePresentationModel;
}

/**
 * INT-04 Plug & Charge chrome — production activation stays DISABLED.
 */
export function PlugAndChargeView({ model }: PlugAndChargeViewProps) {
  return (
    <div className="space-y-6">
      <PageHeader
        title="Plug & Charge"
        description="Sandbox certificate fingerprints for the active organization. Production activation and live session authorization stay DISABLED."
      />

      <Alert variant="info" announce="none" title="Plug & Charge gates">
        {model.gate.detail} Mode:{" "}
        <span className="font-mono text-[0.8125rem]">{model.gate.activationModeLabel}</span>.
      </Alert>

      <section aria-label="Plug and Charge summary" className="grid gap-4 sm:grid-cols-2">
        <MetricCard
          label="Production activation"
          value="Disabled"
          description="PlugAndChargeActivationMode stays DISABLED"
        />
        <MetricCard
          label="Sandbox registration"
          value={model.sandboxRegistrationAllowed ? "Allowed" : "Blocked"}
          description="Fingerprints only — never raw PEMs"
        />
      </section>

      {model.availability === "unavailable" ? (
        <Alert variant="error" announce="assertive" title="Unable to load Plug & Charge">
          {model.errorMessage ?? "Plug & Charge status could not be loaded. Try again shortly."}
        </Alert>
      ) : null}

      {model.availability === "empty" ? (
        <EmptyState
          headingAs="h2"
          kind="empty"
          title="No sandbox certificates"
          description="Station Service returned an empty certificate list. Production activation stays DISABLED."
        />
      ) : null}

      {model.availability === "live" ? (
        <section aria-label="Sandbox Plug and Charge certificates" className="space-y-3">
          <h2 className="font-sans text-[1rem] font-semibold leading-[1.5rem] text-[color:var(--vg-text-primary)]">
            Sandbox certificates
          </h2>
          <ul className="divide-y divide-[color:var(--vg-border)] border border-[color:var(--vg-border)] bg-[color:var(--vg-surface)]">
            {model.certificates.map((item) => (
              <li key={item.id} className="px-4 py-4">
                <div className="flex flex-wrap items-baseline justify-between gap-2">
                  <p className="font-sans text-[0.9375rem] font-medium leading-[1.375rem] text-[color:var(--vg-text-primary)]">
                    {item.kind} · {item.subjectIdentity}
                  </p>
                  <p className="font-sans text-[0.75rem] uppercase tracking-[0.04em] text-[color:var(--vg-text-secondary)]">
                    {item.status}
                  </p>
                </div>
                <p className="mt-1 font-sans text-[0.875rem] leading-[1.375rem] text-[color:var(--vg-text-secondary)]">
                  {item.verificationNote}
                </p>
                <dl className="mt-2 flex flex-wrap gap-x-4 gap-y-1 font-sans text-[0.75rem] leading-[1.125rem] text-[color:var(--vg-text-secondary)]">
                  <div>
                    <dt className="inline">Fingerprint: </dt>
                    <dd className="inline font-mono">{item.fingerprintSha256}</dd>
                  </div>
                  <div>
                    <dt className="inline">Chain: </dt>
                    <dd className="inline font-mono">{item.chainValid ? "valid" : "invalid"}</dd>
                  </div>
                  <div>
                    <dt className="inline">Revoked: </dt>
                    <dd className="inline font-mono">{String(item.revoked)}</dd>
                  </div>
                  <div>
                    <dt className="inline">Created: </dt>
                    <dd className="inline font-mono">{item.createdAt}</dd>
                  </div>
                  {!item.productionClaimHonest ? (
                    <div>
                      <dt className="sr-only">Production claim</dt>
                      <dd className="inline text-[color:var(--vg-warning)]">
                        Production activation claim withheld (DISABLED)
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
