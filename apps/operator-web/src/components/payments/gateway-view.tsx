import { PageHeader } from "@/components/shell/page-header";
import { Alert } from "@/components/ui/alert";
import { MetricCard } from "@/components/ui/metric-card";
import type { GatewayPresentationModel } from "@/lib/gateway-model";

export interface GatewayViewProps {
  model: GatewayPresentationModel;
}

/**
 * PAY-02 licensed gateway chrome — live capture stays DISABLED.
 */
export function GatewayView({ model }: GatewayViewProps) {
  return (
    <div className="space-y-6">
      <PageHeader
        title="Licensed gateway"
        description="Sandbox payment-intent gates for the active organization. Live capture and PAN/CVV stay withheld."
      />

      <Alert variant="info" announce="none" title="Capture gates">
        {model.gate.detail} Reported mode:{" "}
        <span className="font-mono text-[0.8125rem]">{model.gate.liveMode}</span>. Live
        capture: {String(model.gate.liveCaptureAllowed)}. PAN/CVV:{" "}
        {String(model.gate.panCvvAccepted)}. Sandbox intents:{" "}
        {String(model.gate.sandboxIntentsAllowed)}.
      </Alert>

      <section aria-label="Gateway summary" className="grid gap-4 sm:grid-cols-2">
        <MetricCard
          label="Live capture"
          value="Disabled"
          description="GatewayLiveMode stays DISABLED"
        />
        <MetricCard
          label="Sandbox intents"
          value={model.gate.sandboxIntentsAllowed ? "Allowed" : "Blocked"}
          description="Informational sandbox payment intents only"
        />
      </section>

      {model.availability === "unavailable" ? (
        <Alert variant="error" announce="assertive" title="Unable to load gateway status">
          {model.errorMessage ?? "Gateway status could not be loaded. Try again shortly."}
        </Alert>
      ) : null}

      {model.availability === "live" ? (
        <section aria-label="Compliant payment options" className="space-y-3">
          <h2 className="font-sans text-[1rem] font-semibold leading-[1.5rem] text-[color:var(--vg-text-primary)]">
            Compliant options
          </h2>
          <ul className="divide-y divide-[color:var(--vg-border)] border border-[color:var(--vg-border)] bg-[color:var(--vg-surface)]">
            {model.paymentOptions.map(option => (
              <li
                key={option}
                className="px-4 py-3 font-mono text-[0.8125rem] leading-[1.25rem] text-[color:var(--vg-text-primary)]"
              >
                {option}
              </li>
            ))}
          </ul>
          <dl className="grid gap-2 border border-[color:var(--vg-border)] bg-[color:var(--vg-surface)] px-4 py-4 font-sans text-[0.8125rem] leading-[1.25rem] text-[color:var(--vg-text-secondary)] sm:grid-cols-2">
            <div>
              <dt className="inline">Live capture honest: </dt>
              <dd className="inline font-mono">{String(model.liveCaptureHonest)}</dd>
            </div>
            <div>
              <dt className="inline">PAN/CVV honest: </dt>
              <dd className="inline font-mono">{String(model.panCvvHonest)}</dd>
            </div>
          </dl>
        </section>
      ) : null}
    </div>
  );
}
