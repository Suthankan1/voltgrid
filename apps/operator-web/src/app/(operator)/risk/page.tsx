import { FraudRiskQueueView } from "@/components/risk/fraud-risk-queue-view";
import { CollectionPagination } from "@/components/ui/collection-pagination";
import { isCollectionCursor } from "@/lib/collection-pagination";
import { getSession } from "@/lib/auth";
import { getFraudRiskSnapshot } from "@/lib/fraud-risk-api";
import { buildFraudRiskModel } from "@/lib/fraud-risk-model";

export const dynamic = "force-dynamic";

export default async function RiskReviewPage({ searchParams }: {
  searchParams: Promise<{ after?: string | string[]; from?: string | string[] }>;
}) {
  const [session, { after, from }] = await Promise.all([getSession(), searchParams]);
  const organizationId = session.user?.activeOrganizationId ?? null;
  const snapshot = await getFraudRiskSnapshot(organizationId, undefined, after);
  const model = buildFraudRiskModel(snapshot);

  return (
    <>
      <FraudRiskQueueView model={model} limited={snapshot.state === "live" && snapshot.limited} continued={after !== undefined} />
      {organizationId && (after !== undefined || (snapshot.state === "live" && snapshot.nextCursor)) ? (
        <CollectionPagination
          collection="risk"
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
