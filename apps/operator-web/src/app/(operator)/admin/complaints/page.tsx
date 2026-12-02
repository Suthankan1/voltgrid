import { getSession } from "@/lib/auth";
import { getComplaintSupportSnapshot } from "@/lib/complaint-support-api";
import { Alert } from "@/components/ui/alert";

export const dynamic = "force-dynamic";

export default async function ComplaintSupportPage() {
  const session = await getSession();
  const organizationId =
    session.user?.activeOrganizationId || "org_voltgrid_default";
  const snapshot = await getComplaintSupportSnapshot(organizationId);

  return (
    <div className="space-y-6">
      <div className="border-b border-[color:var(--vg-border)] pb-4">
        <h1 className="text-xl font-bold tracking-tight text-[color:var(--vg-text-primary)] sm:text-2xl">
          Complaint support status
        </h1>
        <p className="mt-1 text-sm text-[color:var(--vg-text-secondary)]">
          ADM-03 gate status for {organizationId}. Paid messaging and
          counsel-approved SLA calendars stay DISABLED.
        </p>
      </div>

      <Alert variant="info" announce="none" title="Counsel SLA unverified">
        {snapshot.detail}
      </Alert>

      {snapshot.state !== "live" ? (
        <Alert
          variant="warning"
          announce="polite"
          title="Complaint support status unavailable"
        >
          {snapshot.message} Messaging and SLA timers remain withheld.
        </Alert>
      ) : (
        <dl className="grid gap-3 rounded-md border border-[color:var(--vg-border)] p-4 text-sm sm:grid-cols-2">
          <div>
            <dt className="font-medium text-[color:var(--vg-text-primary)]">
              Partner integration
            </dt>
            <dd className="text-[color:var(--vg-text-secondary)]">
              {snapshot.status.partnerIntegrationMode}
            </dd>
          </div>
          <div>
            <dt className="font-medium text-[color:var(--vg-text-primary)]">
              Messaging
            </dt>
            <dd className="text-[color:var(--vg-text-secondary)]">
              {snapshot.status.messagingMode} (
              {snapshot.status.messagingEnabled ? "enabled" : "disabled"})
            </dd>
          </div>
          <div>
            <dt className="font-medium text-[color:var(--vg-text-primary)]">
              SLA policy
            </dt>
            <dd className="text-[color:var(--vg-text-secondary)]">
              {snapshot.status.slaPolicyMode}
            </dd>
          </div>
          <div>
            <dt className="font-medium text-[color:var(--vg-text-primary)]">
              SLA verification
            </dt>
            <dd className="text-[color:var(--vg-text-secondary)]">
              {snapshot.status.slaVerificationStatus}
            </dd>
          </div>
          <div>
            <dt className="font-medium text-[color:var(--vg-text-primary)]">
              SLA timers
            </dt>
            <dd className="text-[color:var(--vg-text-secondary)]">
              {snapshot.status.slaTimersEnabled ? "On" : "Off"}
            </dd>
          </div>
        </dl>
      )}
    </div>
  );
}
