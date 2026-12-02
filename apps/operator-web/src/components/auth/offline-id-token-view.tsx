import { PageHeader } from "@/components/shell/page-header";
import { Alert } from "@/components/ui/alert";
import { MetricCard } from "@/components/ui/metric-card";
import type { OfflineIdTokenPresentationModel } from "@/lib/offline-id-token-model";

export interface OfflineIdTokenViewProps {
  model: OfflineIdTokenPresentationModel;
}

/**
 * AUTH-02 offline local-list dashboard — SendLocalList stays DISABLED.
 */
export function OfflineIdTokenView({ model }: OfflineIdTokenViewProps) {
  return (
    <div className="space-y-6">
      <PageHeader
        title="Offline local list"
        description="AUTH-02 charger offline idToken / SendLocalList gate for the active organization."
      />

      <Alert variant="info" announce="none" title="Offline local-list gate">
        {model.gateDetail} Reported mode:{" "}
        <span className="font-mono text-[0.8125rem]">{model.modeLabel}</span>.
      </Alert>

      <section aria-label="Offline local-list summary" className="grid gap-4 sm:grid-cols-2">
        <MetricCard
          label="SendLocalList"
          value="Disabled"
          description="OfflineLocalListMode stays DISABLED"
        />
        <MetricCard
          label="Offline idToken authorize"
          value="Disabled"
          description="Charger offline accept stays off"
        />
      </section>

      {model.availability === "unavailable" ? (
        <Alert variant="error" announce="assertive" title="Unable to load offline local-list status">
          {model.errorMessage ?? "Offline local-list status could not be loaded. Try again shortly."}
        </Alert>
      ) : null}

      {model.availability === "live" ? (
        <section aria-label="Gate flags" className="space-y-3">
          <h2 className="font-sans text-[1rem] font-semibold leading-[1.5rem] text-[color:var(--vg-text-primary)]">
            Gate flags
          </h2>
          <dl className="grid gap-2 border border-[color:var(--vg-border)] bg-[color:var(--vg-surface)] px-4 py-4 font-sans text-[0.8125rem] leading-[1.25rem] text-[color:var(--vg-text-secondary)] sm:grid-cols-2">
            <div>
              <dt className="inline">SendLocalList enabled: </dt>
              <dd className="inline font-mono">{String(model.sendLocalListEnabled)}</dd>
            </div>
            <div>
              <dt className="inline">Local-list sync allowed: </dt>
              <dd className="inline font-mono">{String(model.localListSyncAllowed)}</dd>
            </div>
            <div>
              <dt className="inline">Offline idToken authorize: </dt>
              <dd className="inline font-mono">{String(model.offlineAuthorizeAllowed)}</dd>
            </div>
            <div>
              <dt className="inline">CommercialActivation wired: </dt>
              <dd className="inline font-mono">{String(model.commercialActivationWired)}</dd>
            </div>
          </dl>
        </section>
      ) : null}
    </div>
  );
}
