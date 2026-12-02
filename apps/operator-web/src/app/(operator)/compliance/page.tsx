import { ComplianceRegistryView } from "@/components/compliance/compliance-registry-view";
import { getSession } from "@/lib/auth";
import { getComplianceRegistrySnapshot } from "@/lib/compliance-registry-api";
import { buildComplianceRegistryModel } from "@/lib/compliance-registry-model";

export const dynamic = "force-dynamic";

export default async function ComplianceRegistryPage() {
  const session = await getSession();
  const organizationId = session.user?.activeOrganizationId ?? null;
  const snapshot = await getComplianceRegistrySnapshot(organizationId);
  const model = buildComplianceRegistryModel(snapshot);

  return <ComplianceRegistryView model={model} />;
}
