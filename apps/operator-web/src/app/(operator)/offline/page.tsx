import { OfflineResilienceView } from "@/components/offline/offline-resilience-view";
import { getSession } from "@/lib/auth";
import { getOfflineResilienceSnapshot } from "@/lib/offline-resilience-api";
import { buildOfflineResilienceModel } from "@/lib/offline-resilience-model";

export const dynamic = "force-dynamic";

export default async function OfflineResiliencePage() {
  const session = await getSession();
  const organizationId = session.user?.activeOrganizationId ?? null;
  const snapshot = await getOfflineResilienceSnapshot(organizationId);
  const model = buildOfflineResilienceModel(snapshot);

  return <OfflineResilienceView model={model} />;
}
