import { CollectionPagination } from "@/components/ui/collection-pagination";
import { isCollectionCursor } from "@/lib/collection-pagination";
import { getSession } from "@/lib/auth";
import { getNotificationOutboxSnapshot } from "@/lib/notification-outbox-api";
import { Alert } from "@/components/ui/alert";
import { EmptyState } from "@/components/ui/empty-state";

export const dynamic = "force-dynamic";

export default async function NotificationOutboxPage({ searchParams }: {
  searchParams: Promise<{ after?: string | string[]; from?: string | string[] }>;
}) {
  const [session, { after, from }] = await Promise.all([getSession(), searchParams]);
  const organizationId = session.user?.activeOrganizationId ?? null;
  const snapshot = await getNotificationOutboxSnapshot(organizationId, after);
  const organizationLabel =
    snapshot.organizationId || "organization context missing";

  return (
    <div className="space-y-6">
      <div className="border-b border-[color:var(--vg-border)] pb-4">
        <h1 className="text-xl font-bold tracking-tight text-[color:var(--vg-text-primary)] sm:text-2xl">
          Notification outbox
        </h1>
        <p className="mt-1 text-sm text-[color:var(--vg-text-secondary)]">
          Redacted outbox entries for {organizationLabel}, newest first.
          Paid email, SMS, and push are disabled. SENT_LOCAL indicates sandbox capture.
        </p>
      </div>

      <Alert variant="info" announce="none" title="Paid providers withheld">
        {snapshot.providerDetail} Mode reported to UI:{" "}
        {snapshot.provider.paidProviderMode}.
      </Alert>

      {snapshot.state === "live" && snapshot.limited && (
        <Alert variant="info" announce="polite" title="Limited outbox list">
          Pagination is unavailable. This list shows up to 50 recent entries.
        </Alert>
      )}

      {snapshot.state !== "live" ? (
        <Alert
          variant="warning"
          announce="polite"
          title="Outbox unavailable"
        >
          {snapshot.message} Unavailable data is never shown as an empty outbox.
        </Alert>
      ) : snapshot.entries.length === 0 ? (
        <EmptyState
          kind="empty"
          title={after === undefined ? "No outbox rows" : "No more entries on this page"}
          description={after === undefined ? "No notification outbox entries were returned for this organization." : "Return to an earlier page to see recent entries."}
        />
      ) : (
        <div className="overflow-x-auto rounded-md border border-[color:var(--vg-border)]">
          <table className="min-w-full divide-y divide-[color:var(--vg-border)] text-left text-sm">
            <thead className="bg-[color:var(--vg-surface-muted)] text-[color:var(--vg-text-secondary)]">
              <tr>
                <th scope="col" className="px-3 py-2 font-medium">
                  Status
                </th>
                <th scope="col" className="px-3 py-2 font-medium">
                  Channel
                </th>
                <th scope="col" className="px-3 py-2 font-medium">
                  Event
                </th>
                <th scope="col" className="px-3 py-2 font-medium">
                  Recipient
                </th>
                <th scope="col" className="px-3 py-2 font-medium">
                  Remote delivery
                </th>
                <th scope="col" className="px-3 py-2 font-medium">
                  Updated
                </th>
              </tr>
            </thead>
            <tbody className="divide-y divide-[color:var(--vg-border)]">
              {snapshot.entries.map(entry => (
                <tr key={entry.id}>
                  <td className="px-3 py-2 text-[color:var(--vg-text-primary)]">
                    {entry.status === "SKIPPED_DISABLED"
                      ? "Skipped · delivery disabled"
                      : entry.status}
                  </td>
                  <td className="px-3 py-2 text-[color:var(--vg-text-primary)]">
                    {entry.channel}
                  </td>
                  <td className="px-3 py-2 text-[color:var(--vg-text-secondary)]">
                    {entry.eventType}
                  </td>
                  <td className="px-3 py-2 font-mono text-[0.75rem] text-[color:var(--vg-text-secondary)]">
                    {entry.recipientSubjectId}
                  </td>
                  <td className="px-3 py-2 text-[color:var(--vg-text-primary)]">
                    {entry.remoteDeliveryClaimed ? "Claimed" : "Not claimed"}
                  </td>
                  <td className="px-3 py-2 font-mono text-[0.75rem] text-[color:var(--vg-text-secondary)]">
                    {entry.updatedAt}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
      {organizationId && (after !== undefined || (snapshot.state === "live" && snapshot.nextCursor)) ? (
        <CollectionPagination
          collection="outbox"
          organizationId={organizationId}
          current={isCollectionCursor(after) ? after : null}
          previous={from === "" || isCollectionCursor(from) ? from : null}
          next={snapshot.state === "live" ? snapshot.nextCursor : null}
          restartOnly={snapshot.state !== "live"}
        />
      ) : null}
    </div>
  );
}
