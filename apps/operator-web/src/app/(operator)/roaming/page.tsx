import { RoamingSettlementView } from "@/components/roaming/roaming-settlement-view";
import { getSession } from "@/lib/auth";
import { getRoamingSettlementSnapshot } from "@/lib/roaming-settlement-api";
import { buildRoamingSettlementModel } from "@/lib/roaming-settlement-model";

export const dynamic = "force-dynamic";

export default async function RoamingSettlementPage() {
  const session = await getSession();
  const organizationId = session.user?.activeOrganizationId ?? null;
  const snapshot = await getRoamingSettlementSnapshot(organizationId);
  const model = buildRoamingSettlementModel(snapshot);

  return <RoamingSettlementView model={model} />;
}
