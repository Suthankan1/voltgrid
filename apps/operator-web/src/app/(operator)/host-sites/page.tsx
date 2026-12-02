import { HostPortalView } from "@/components/host/host-portal-view";
import { getSession } from "@/lib/auth";
import { getHostPortalSnapshot } from "@/lib/host-portal-api";
import { buildHostPortalModel } from "@/lib/host-portal-model";

export const dynamic = "force-dynamic";

export default async function HostSitesPage() {
  const session = await getSession();
  const organizationId = session.user?.activeOrganizationId ?? null;
  const snapshot = await getHostPortalSnapshot(organizationId);
  const model = buildHostPortalModel(snapshot);

  return <HostPortalView model={model} />;
}
