import { FleetPortalView } from "@/components/fleets/fleet-portal-view";
import { getSession } from "@/lib/auth";
import { getFleetPortalSnapshot } from "@/lib/fleet-portal-api";
import { buildFleetPortalModel } from "@/lib/fleet-portal-model";

export const dynamic = "force-dynamic";

export default async function FleetsPage() {
  const session = await getSession();
  const organizationId = session.user?.activeOrganizationId ?? null;
  const snapshot = await getFleetPortalSnapshot(organizationId);
  const model = buildFleetPortalModel(snapshot);

  return <FleetPortalView model={model} />;
}
