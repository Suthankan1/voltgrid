import { SlaAnalyticsView } from "@/components/sla/sla-analytics-view";
import { getSession } from "@/lib/auth";
import { getSlaAnalyticsSnapshot } from "@/lib/sla-analytics-api";
import { buildSlaAnalyticsModel } from "@/lib/sla-analytics-model";

export const dynamic = "force-dynamic";

export default async function SlaAnalyticsPage() {
  const session = await getSession();
  const organizationId = session.user?.activeOrganizationId ?? null;
  const snapshot = await getSlaAnalyticsSnapshot(organizationId);
  const model = buildSlaAnalyticsModel(snapshot);

  return <SlaAnalyticsView model={model} />;
}
