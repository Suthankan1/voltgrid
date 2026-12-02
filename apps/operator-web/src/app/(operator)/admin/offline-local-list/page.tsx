import { OfflineIdTokenView } from "@/components/auth/offline-id-token-view";
import { getSession } from "@/lib/auth";
import { getOfflineIdTokenSnapshot } from "@/lib/offline-id-token-api";
import { buildOfflineIdTokenModel } from "@/lib/offline-id-token-model";

export const dynamic = "force-dynamic";

export default async function OfflineLocalListPage() {
  const session = await getSession();
  const organizationId = session.user?.activeOrganizationId ?? null;
  const snapshot = await getOfflineIdTokenSnapshot(organizationId);
  const model = buildOfflineIdTokenModel(snapshot);

  return <OfflineIdTokenView model={model} />;
}
