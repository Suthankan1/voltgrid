import { PageHeader } from "@/components/shell/page-header";
import { Alert } from "@/components/ui/alert";
import { EmptyState } from "@/components/ui/empty-state";
import { MetricCard } from "@/components/ui/metric-card";
import type { OperationalTicketsPresentationModel } from "@/lib/operational-tickets-model";

export interface TicketsTriageViewProps {
  model: OperationalTicketsPresentationModel;
  continuation?: boolean;
  limited?: boolean;
}

function formatStatus(status: string): string {
  return status.replaceAll("_", " ");
}

/**
 * OPS-02 operational ticket triage queue — partner bridge and auto-intake stay DISABLED.
 */
export function TicketsTriageView({ model, continuation, limited }: TicketsTriageViewProps) {
  return (
    <div className="space-y-6">
      <PageHeader
        title="Tickets"
        description="Tickets for the active organization, most recently updated first."
      />

      {limited && (
        <Alert variant="info" announce="polite" title="Limited ticket list">
          Pagination is unavailable. This list shows up to 50 recent tickets.
        </Alert>
      )}

      <Alert variant="info" announce="none" title="Partner and auto-intake gates">
        {model.partnerGate.detail} Reported mode:{" "}
        <span className="font-mono text-[0.8125rem]">
          {model.partnerGate.partnerModeLabel}
        </span>
        . Automatic ticket notifications are disabled.
      </Alert>

      <section
        aria-label="Ticket queue summary"
        className="grid gap-4 sm:grid-cols-2"
      >
        <MetricCard
          label="Open"
          value={model.openCount}
          description={
            model.availability === "unavailable"
              ? "Ticket queue could not be loaded"
              : "Tickets awaiting assignment on this page"
          }
        />
        <MetricCard
          label="Assigned"
          value={model.assignedCount}
          description={
            model.availability === "unavailable"
              ? "Ticket queue could not be loaded"
              : "Tickets with an assignee on this page"
          }
        />
      </section>

      {model.availability === "unavailable" ? (
        <Alert variant="error" announce="assertive" title="Unable to load tickets">
          {model.errorMessage ??
            "Operational tickets could not be loaded. Try again shortly."}
        </Alert>
      ) : null}

      {model.availability === "empty" ? (
        <EmptyState
          headingAs="h2"
          kind="empty"
          title={continuation ? "No more tickets on this page" : "No operational tickets"}
          description={continuation ? "Return to an earlier page to see recent tickets." : "Operations Service returned an empty triage queue for this organization."}
        />
      ) : null}

      {model.availability === "live" ? (
        <section aria-label="Operational ticket list" className="space-y-3">
          <h2 className="font-sans text-[1rem] font-semibold leading-[1.5rem] text-[color:var(--vg-text-primary)]">
            Queue
          </h2>
          <ul className="divide-y divide-[color:var(--vg-border)] border border-[color:var(--vg-border)] bg-[color:var(--vg-surface)]">
            {model.items.map((item) => (
              <li key={item.id} className="px-4 py-4">
                <div className="flex flex-wrap items-baseline justify-between gap-2">
                  <p className="font-mono text-[0.8125rem] text-[color:var(--vg-text-secondary)]">
                    {item.referenceCode}
                  </p>
                  <p className="font-sans text-[0.75rem] uppercase tracking-[0.04em] text-[color:var(--vg-text-secondary)]">
                    {formatStatus(item.status)} · {item.severity}
                  </p>
                </div>
                <p className="mt-1 font-sans text-[0.9375rem] font-medium leading-[1.375rem] text-[color:var(--vg-text-primary)]">
                  {item.subject}
                </p>
                <dl className="mt-2 flex flex-wrap gap-x-4 gap-y-1 font-sans text-[0.75rem] leading-[1.125rem] text-[color:var(--vg-text-secondary)]">
                  <div>
                    <dt className="inline">Source: </dt>
                    <dd className="inline">{formatStatus(item.source)}</dd>
                  </div>
                  <div>
                    <dt className="inline">Updated: </dt>
                    <dd className="inline font-mono">{item.updatedAt}</dd>
                  </div>
                  {item.assigneeSubjectId ? (
                    <div>
                      <dt className="inline">Assignee: </dt>
                      <dd className="inline font-mono">{item.assigneeSubjectId}</dd>
                    </div>
                  ) : null}
                  {item.stationHref && item.stationId ? (
                    <div>
                      <dt className="inline">Station: </dt>
                      <dd className="inline">
                        <a
                          href={item.stationHref}
                          className="font-mono text-[color:var(--vg-brand)] underline-offset-2 hover:underline"
                        >
                          {item.stationId}
                        </a>
                      </dd>
                    </div>
                  ) : null}
                  {item.transactionId ? (
                    <div>
                      <dt className="inline">Session: </dt>
                      <dd className="inline font-mono">{item.transactionId}</dd>
                    </div>
                  ) : null}
                  {!item.partnerClaimHonest ? (
                    <div>
                      <dt className="sr-only">Partner claim</dt>
                      <dd className="inline text-[color:var(--vg-warning)]">
                        Partner mode claim withheld (DISABLED)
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
