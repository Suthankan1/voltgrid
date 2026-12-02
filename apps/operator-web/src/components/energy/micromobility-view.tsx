import { PageHeader } from "@/components/shell/page-header";
import { Alert } from "@/components/ui/alert";
import { EmptyState } from "@/components/ui/empty-state";
import { MetricCard } from "@/components/ui/metric-card";
import type { MicromobilityPresentationModel } from "@/lib/micromobility-model";

export interface MicromobilityViewProps {
  model: MicromobilityPresentationModel;
}

/**
 * MIC-01 micromobility chrome — battery swap stays DISABLED.
 */
export function MicromobilityView({ model }: MicromobilityViewProps) {
  return (
    <div className="space-y-6">
      <PageHeader
        title="Micromobility"
        description="Review two- and three-wheeler EVSE capabilities. Battery swap stays disabled; no passenger-car assumptions."
      />

      <Alert variant="info" announce="none" title="Micromobility gates">
        {model.gate.detail} Reported mode:{" "}
        <span className="font-mono text-[0.8125rem]">{model.gate.batterySwapMode}</span>.
        Battery swap: {String(model.gate.batterySwapAllowed)}. Swap claimed:{" "}
        {String(model.gate.batterySwapClaimed)}. Profile registration:{" "}
        {String(model.gate.profileRegistrationAllowed)}.
      </Alert>

      <section aria-label="Micromobility summary" className="grid gap-4 sm:grid-cols-2">
        <MetricCard
          label="EVSE capabilities"
          value={model.capabilityCount}
          description={
            model.availability === "needs-evse"
              ? "Select an EVSE with ?stationId=&evseId="
              : model.availability === "unavailable"
                ? "Micromobility capabilities could not be loaded"
                : "Active-organization EVSE capabilities"
          }
        />
        <MetricCard
          label="Battery swap"
          value="Disabled"
          description="BatterySwapMode stays DISABLED"
        />
      </section>

      {model.availability === "unavailable" ? (
        <Alert variant="error" announce="assertive" title="Unable to load micromobility">
          {model.errorMessage ??
            "Micromobility data could not be loaded. Try again shortly."}
        </Alert>
      ) : null}

      {model.availability === "needs-evse" ? (
        <EmptyState
          headingAs="h2"
          kind="empty"
          title="Station and EVSE required"
          description="Open this page with ?stationId=…&evseId=… to list micromobility EVSE capabilities. Battery swap stays DISABLED."
        />
      ) : null}

      {model.availability === "empty" ? (
        <EmptyState
          headingAs="h2"
          kind="empty"
          title="No micromobility capabilities"
          description={`Station Service returned no capabilities for ${model.stationId} EVSE ${model.evseId}. Battery swap stays DISABLED.`}
        />
      ) : null}

      {model.availability === "live" ? (
        <section aria-label="Micromobility EVSE capabilities" className="space-y-3">
          <h2 className="font-sans text-[1rem] font-semibold leading-[1.5rem] text-[color:var(--vg-text-primary)]">
            Capabilities · {model.stationId} · EVSE {model.evseId}
          </h2>
          <ul className="divide-y divide-[color:var(--vg-border)] border border-[color:var(--vg-border)] bg-[color:var(--vg-surface)]">
            {model.items.map(item => (
              <li key={item.id} className="px-4 py-4">
                <div className="flex flex-wrap items-baseline justify-between gap-2">
                  <p className="font-sans text-[0.9375rem] font-medium leading-[1.375rem] text-[color:var(--vg-text-primary)]">
                    {item.status} · {item.stationLabel}
                  </p>
                  <p className="font-sans text-[0.75rem] uppercase tracking-[0.04em] text-[color:var(--vg-text-secondary)]">
                    supportsBatterySwap={String(item.supportsBatterySwapHonest)}
                  </p>
                </div>
                <p className="mt-1 font-sans text-[0.875rem] leading-[1.375rem] text-[color:var(--vg-text-secondary)]">
                  {item.vehicleClass} · {item.connectorType} · source {item.capabilitySource}
                </p>
                <dl className="mt-2 flex flex-wrap gap-x-4 gap-y-1 font-sans text-[0.75rem] leading-[1.125rem] text-[color:var(--vg-text-secondary)]">
                  <div>
                    <dt className="inline">Capability ID: </dt>
                    <dd className="inline font-mono">{item.id}</dd>
                  </div>
                  <div>
                    <dt className="inline">Charging: </dt>
                    <dd className="inline font-mono">{String(item.supportsCharging)}</dd>
                  </div>
                  <div>
                    <dt className="inline">Swap claim: </dt>
                    <dd className="inline font-mono">
                      {String(item.supportsBatterySwapClaim)} (treated as false)
                    </dd>
                  </div>
                  <div>
                    <dt className="inline">Verified: </dt>
                    <dd className="inline font-mono">{item.verifiedAt ?? "—"}</dd>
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
