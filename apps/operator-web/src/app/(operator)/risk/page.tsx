import { FraudRiskQueueView } from "@/components/risk/fraud-risk-queue-view";
import { getSession } from "@/lib/auth";
import { getFraudRiskSnapshot } from "@/lib/fraud-risk-api";
import { buildFraudRiskModel } from "@/lib/fraud-risk-model";

export const dynamic = "force-dynamic";

export default async function RiskReviewPage() {
  const session = await getSession();
  const organizationId = session.user?.activeOrganizationId ?? null;
  const snapshot = await getFraudRiskSnapshot(organizationId);
  const model = buildFraudRiskModel(snapshot);

  return <FraudRiskQueueView model={model} />;
}
