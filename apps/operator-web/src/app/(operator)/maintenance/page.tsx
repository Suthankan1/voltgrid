import { PredictiveMaintenanceView } from "@/components/maintenance/predictive-maintenance-view";
import { CollectionPagination } from "@/components/ui/collection-pagination";
import { isCollectionCursor } from "@/lib/collection-pagination";
import { getSession } from "@/lib/auth";
import { getPredictiveMaintenanceSnapshot } from "@/lib/predictive-maintenance-api";
import { buildPredictiveMaintenanceModel } from "@/lib/predictive-maintenance-model";

export const dynamic = "force-dynamic";

export default async function MaintenanceAnomaliesPage({ searchParams }: {
  searchParams: Promise<{ after?: string | string[]; from?: string | string[] }>;
}) {
  const [session, { after, from }] = await Promise.all([getSession(), searchParams]);
  const organizationId = session.user?.activeOrganizationId ?? null;
  const snapshot = await getPredictiveMaintenanceSnapshot(organizationId, after);
  const model = buildPredictiveMaintenanceModel(snapshot);

  return (
    <>
      <PredictiveMaintenanceView model={model} limited={snapshot.state === "live" && snapshot.limited} continued={after !== undefined} />
      {organizationId && (after !== undefined || (snapshot.state === "live" && snapshot.nextCursor)) ? (
        <CollectionPagination
          collection="maintenance"
          organizationId={organizationId}
          current={isCollectionCursor(after) ? after : null}
          previous={from === "" || isCollectionCursor(from) ? from : null}
          next={snapshot.state === "live" ? snapshot.nextCursor : null}
          restartOnly={snapshot.state !== "live"}
        />
      ) : null}
    </>
  );
}
