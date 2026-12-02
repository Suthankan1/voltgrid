import { PrivacyRetentionView } from "@/components/admin/privacy-retention-view";
import { getSession } from "@/lib/auth";
import { getPrivacyRetentionSnapshot } from "@/lib/privacy-retention-api";
import { buildPrivacyRetentionModel } from "@/lib/privacy-retention-model";

export const dynamic = "force-dynamic";

export default async function PrivacyRetentionPage() {
  const session = await getSession();
  const organizationId = session.user?.activeOrganizationId ?? null;
  const snapshot = await getPrivacyRetentionSnapshot(organizationId);
  const model = buildPrivacyRetentionModel(snapshot);

  return <PrivacyRetentionView model={model} />;
}
