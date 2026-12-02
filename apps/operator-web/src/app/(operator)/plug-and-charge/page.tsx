import { PlugAndChargeView } from "@/components/plug-and-charge/plug-and-charge-view";
import { getSession } from "@/lib/auth";
import { getPlugAndChargeSnapshot } from "@/lib/plug-and-charge-api";
import { buildPlugAndChargeModel } from "@/lib/plug-and-charge-model";

export const dynamic = "force-dynamic";

export default async function PlugAndChargePage() {
  const session = await getSession();
  const organizationId = session.user?.activeOrganizationId ?? null;
  const snapshot = await getPlugAndChargeSnapshot(organizationId);
  const model = buildPlugAndChargeModel(snapshot);

  return <PlugAndChargeView model={model} />;
}
