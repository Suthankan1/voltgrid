import { TicketsTriageView } from "@/components/tickets/tickets-triage-view";
import { CollectionPagination } from "@/components/ui/collection-pagination";
import { getSession } from "@/lib/auth";
import { getOperationalTicketsSnapshot } from "@/lib/operational-tickets-api";
import { buildOperationalTicketsModel } from "@/lib/operational-tickets-model";
import { isCollectionCursor, collectionPageHref } from "@/lib/collection-pagination";

export const dynamic = "force-dynamic";

export default async function TicketsPage({ searchParams }: {
  searchParams: Promise<{ after?: string | string[]; from?: string | string[] }>;
}) {
  const [session, { after, from }] = await Promise.all([getSession(), searchParams]);
  const organizationId = session.user?.activeOrganizationId ?? null;
  const snapshot = await getOperationalTicketsSnapshot(organizationId, after);
  const current = isCollectionCursor(after) ? after : null;
  const previous = from === "" || isCollectionCursor(from) ? from : null;
  const model = buildOperationalTicketsModel(snapshot, collectionPageHref("tickets", current, previous));

  return (
    <>
      <TicketsTriageView
        model={model}
        continuation={after !== undefined}
        limited={snapshot.state === "live" && snapshot.limited}
      />
      {organizationId && (after !== undefined || (snapshot.state === "live" && snapshot.nextCursor)) ? (
        <CollectionPagination
          collection="tickets"
          organizationId={organizationId}
          current={current}
          previous={previous}
          next={snapshot.state === "live" ? snapshot.nextCursor : null}
          restartOnly={snapshot.state === "unavailable"}
        />
      ) : null}
    </>
  );
}
