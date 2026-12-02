import { CommissioningView } from "@/components/commissioning/commissioning-view";
import { getSession } from "@/lib/auth";
import { getCommissioningSnapshot } from "@/lib/commissioning-api";
import { buildCommissioningModel } from "@/lib/commissioning-model";

export const dynamic = "force-dynamic";

export default async function CommissioningPage() {
  const session = await getSession();
  const organizationId = session.user?.activeOrganizationId ?? null;
  const siteId = process.env.OPERATOR_SITE_ID ?? null;
  const caseKey = process.env.COMMISSIONING_CASE_KEY ?? null;
  const snapshot = await getCommissioningSnapshot({ organizationId, siteId, caseKey });
  const model = buildCommissioningModel(snapshot);

  return <CommissioningView model={model} />;
}
