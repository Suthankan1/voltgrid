import { RefundView } from "@/components/payments/refund-view";
import { getSession } from "@/lib/auth";
import { getRefundSnapshot } from "@/lib/refund-api";
import { buildRefundModel } from "@/lib/refund-model";

export const dynamic = "force-dynamic";

export default async function RefundsPage() {
  const session = await getSession();
  const organizationId = session.user?.activeOrganizationId ?? null;
  const snapshot = await getRefundSnapshot(organizationId);
  const model = buildRefundModel(snapshot);

  return <RefundView model={model} />;
}
