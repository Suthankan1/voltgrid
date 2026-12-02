import { PromotionView } from "@/components/payments/promotion-view";
import { getSession } from "@/lib/auth";
import { getPromotionSnapshot } from "@/lib/promotion-api";
import { buildPromotionModel } from "@/lib/promotion-model";

export const dynamic = "force-dynamic";

export default async function PromotionsPage() {
  const session = await getSession();
  const organizationId = session.user?.activeOrganizationId ?? null;
  const snapshot = await getPromotionSnapshot(organizationId);
  const model = buildPromotionModel(snapshot);

  return <PromotionView model={model} />;
}
